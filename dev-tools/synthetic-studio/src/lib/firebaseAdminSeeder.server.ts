import '@tanstack/react-start/server-only'
import fs from 'node:fs'
import path from 'node:path'
import { applicationDefault, cert, getApps, initializeApp, App } from 'firebase-admin/app'
import { FieldValue, Firestore, getFirestore } from 'firebase-admin/firestore'
import {
  FirestoreSeedAdapter,
  ProfileWriteOperation,
  StoredProfileSnapshot,
  TargetSafetyCheck,
  evaluateStagingTargetSafety,
} from './seederCore'
import { SeedBatchRecord } from './orynSchema'

const BATCH_HISTORY_FILE = path.resolve(process.cwd(), '.synthetic-batches.json')

function readServiceAccountProjectId(): { projectId?: string; credentialPath?: string } {
  const credPath =
    process.env.ORYN_STAGING_SERVICE_ACCOUNT_PATH?.trim() ||
    process.env.GOOGLE_APPLICATION_CREDENTIALS?.trim()
  if (!credPath) return {}
  try {
    const resolved = path.resolve(credPath)
    if (!fs.existsSync(resolved)) return { credentialPath: resolved }
    const json = JSON.parse(fs.readFileSync(resolved, 'utf8')) as { project_id?: string }
    return { projectId: json.project_id, credentialPath: resolved }
  } catch {
    return { credentialPath: credPath }
  }
}

export function resolveStagingSafetyCheck(overrideMode?: 'staging_service_account' | 'emulator'): TargetSafetyCheck {
  const emulatorHost =
    overrideMode === 'emulator'
      ? process.env.FIRESTORE_EMULATOR_HOST?.trim() || '127.0.0.1:8085'
      : overrideMode === 'staging_service_account'
        ? undefined
        : process.env.FIRESTORE_EMULATOR_HOST?.trim()

  const { projectId: saProjectId } = readServiceAccountProjectId()
  const blockedProd = (process.env.ORYN_PRODUCTION_PROJECT_IDS || 'gen-lang-client-0154582645')
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean)

  return evaluateStagingTargetSafety({
    emulatorHost,
    serviceAccountProjectId: saProjectId,
    stagingProjectId: process.env.ORYN_STAGING_PROJECT_ID,
    explicitAllowedStagingId: process.env.ORYN_STAGING_PROJECT_ID,
    blockedProductionIds: blockedProd,
    databaseId: process.env.ORYN_STAGING_DATABASE_ID,
  })
}

let cachedApp: App | null = null

function getAdminFirestore(safety: TargetSafetyCheck): Firestore {
  if (!safety.allowed) {
    throw new Error(safety.reason)
  }

  if (safety.mode === 'emulator' && !process.env.FIRESTORE_EMULATOR_HOST) {
    process.env.FIRESTORE_EMULATOR_HOST = '127.0.0.1:8085'
  }

  const appName = `oryn-synthetic-${safety.mode}-${safety.projectId}`
  if (!cachedApp) {
    const existing = getApps().find((a) => a.name === appName)
    if (existing) {
      cachedApp = existing
    } else if (safety.mode === 'emulator') {
      cachedApp = initializeApp({ projectId: safety.projectId }, appName)
    } else {
      const { credentialPath } = readServiceAccountProjectId()
      if (credentialPath && fs.existsSync(credentialPath)) {
        const serviceAccount = JSON.parse(fs.readFileSync(credentialPath, 'utf8'))
        cachedApp = initializeApp(
          { credential: cert(serviceAccount), projectId: safety.projectId },
          appName
        )
      } else {
        cachedApp = initializeApp(
          { credential: applicationDefault(), projectId: safety.projectId },
          appName
        )
      }
    }
  }

  return safety.databaseId
    ? getFirestore(cachedApp, safety.databaseId)
    : getFirestore(cachedApp)
}

export function createAdminAdapter(safety: TargetSafetyCheck): FirestoreSeedAdapter | null {
  if (!safety.allowed) return null
  const db = getAdminFirestore(safety)
  const profilesCol = db.collection('profiles')
  const batchesCol = db.collection('_synthetic_batches')

  return {
    async getProfileSnapshots(docIds: string[]): Promise<StoredProfileSnapshot[]> {
      if (docIds.length === 0) return []
      const results: StoredProfileSnapshot[] = []
      for (let i = 0; i < docIds.length; i += 200) {
        const chunk = docIds.slice(i, i + 200)
        const refs = chunk.map((id) => profilesCol.doc(id))
        const snaps = await db.getAll(...refs)
        for (const snap of snaps) {
          results.push({
            id: snap.id,
            exists: snap.exists,
            isSynthetic: snap.exists && snap.get('isSynthetic') === true,
            seedBatchId: snap.exists ? (snap.get('seedBatchId') as string | undefined) : undefined,
            createdAt: snap.exists ? snap.get('createdAt') : undefined,
          })
        }
      }
      return results
    },

    async querySyntheticBatchIds(seedBatchId: string): Promise<StoredProfileSnapshot[]> {
      const querySnap = await profilesCol
        .where('isSynthetic', '==', true)
        .where('seedBatchId', '==', seedBatchId)
        .get()
      return querySnap.docs.map((snap) => ({
        id: snap.id,
        exists: snap.exists,
        isSynthetic: snap.get('isSynthetic') === true,
        seedBatchId: snap.get('seedBatchId') as string | undefined,
      }))
    },

    async commitUpserts(ops: ProfileWriteOperation[]): Promise<number> {
      let written = 0
      for (let i = 0; i < ops.length; i += 400) {
        const chunk = ops.slice(i, i + 400)
        const batch = db.batch()
        for (const op of chunk) {
          batch.set(profilesCol.doc(op.docId), op.payload, { merge: false })
        }
        await batch.commit()
        written += chunk.length
      }
      return written
    },

    async commitBatchDeletes(docIds: string[]): Promise<number> {
      let deleted = 0
      for (let i = 0; i < docIds.length; i += 400) {
        const chunk = docIds.slice(i, i + 400)
        const batch = db.batch()
        for (const id of chunk) {
          batch.delete(profilesCol.doc(id))
        }
        await batch.commit()
        deleted += chunk.length
      }
      return deleted
    },

    async saveBatchHistory(record: SeedBatchRecord): Promise<void> {
      await batchesCol.doc(record.seedBatchId).set(
        {
          ...record,
          updatedAt: FieldValue.serverTimestamp(),
        },
        { merge: true }
      )
    },
  }
}

export function getServerTimestampSentinel() {
  return FieldValue.serverTimestamp()
}

export function loadLocalBatchHistory(): SeedBatchRecord[] {
  try {
    if (!fs.existsSync(BATCH_HISTORY_FILE)) return []
    const raw = fs.readFileSync(BATCH_HISTORY_FILE, 'utf8')
    const parsed = JSON.parse(raw)
    return Array.isArray(parsed) ? (parsed as SeedBatchRecord[]) : []
  } catch {
    return []
  }
}

export function upsertLocalBatchHistory(record: SeedBatchRecord): SeedBatchRecord[] {
  const existing = loadLocalBatchHistory()
  const filtered = existing.filter((r) => r.seedBatchId !== record.seedBatchId)
  const next = [record, ...filtered].slice(0, 50)
  fs.writeFileSync(BATCH_HISTORY_FILE, JSON.stringify(next, null, 2), 'utf8')
  return next
}

export function markLocalBatchPurged(seedBatchId: string): SeedBatchRecord[] {
  const existing = loadLocalBatchHistory()
  const next = existing.map((r) =>
    r.seedBatchId === seedBatchId
      ? { ...r, status: 'purged' as const, updatedAtIso: new Date().toISOString() }
      : r
  )
  fs.writeFileSync(BATCH_HISTORY_FILE, JSON.stringify(next, null, 2), 'utf8')
  return next
}
