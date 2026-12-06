import { SeedBatchRecord, SyntheticDiscoveryProfile } from './orynSchema'
import { validateSyntheticBatch } from './syntheticValidator'

export interface TargetSafetyCheck {
  allowed: boolean
  mode: 'emulator' | 'staging_service_account' | 'blocked'
  projectId: string
  databaseId: string
  reason: string
}

export interface TargetEnvInput {
  emulatorHost?: string
  stagingProjectId?: string
  serviceAccountProjectId?: string
  explicitAllowedStagingId?: string
  blockedProductionIds?: string[]
  databaseId?: string
}

const DEFAULT_BLOCKED_PROD_IDS = ['oryn-prod', 'oryn-production', 'oryn-live', 'production', 'prod']

export function evaluateStagingTargetSafety(env: TargetEnvInput): TargetSafetyCheck {
  const databaseId =
    env.databaseId?.trim() || 'ai-studio-android-oryn-c5e69a3e-6da1-4e55-886e-a4b9526e311b'

  if (env.emulatorHost?.trim()) {
    return {
      allowed: true,
      mode: 'emulator',
      projectId: env.stagingProjectId?.trim() || 'oryn-emulator-local',
      databaseId,
      reason: `Connected safely to Firestore Emulator Suite (${env.emulatorHost.trim()}).`,
    }
  }

  const resolvedProjectId =
    env.serviceAccountProjectId?.trim() || env.stagingProjectId?.trim() || ''

  if (!resolvedProjectId) {
    return {
      allowed: false,
      mode: 'blocked',
      projectId: 'unconfigured',
      databaseId,
      reason:
        'No staging Firebase service account JSON or ORYN_STAGING_PROJECT_ID configured. Writes are blocked by default.',
    }
  }

  const blocklist = new Set(
    [...DEFAULT_BLOCKED_PROD_IDS, ...(env.blockedProductionIds ?? [])]
      .map((s) => s.trim().toLowerCase())
      .filter(Boolean)
  )

  const lowerId = resolvedProjectId.toLowerCase()
  const looksLikeProduction =
    blocklist.has(lowerId) ||
    /(^|[-_])(prod|production|live)($|[-_])/.test(lowerId)

  if (looksLikeProduction) {
    return {
      allowed: false,
      mode: 'blocked',
      projectId: resolvedProjectId,
      databaseId,
      reason: `Rejected Firebase project "${resolvedProjectId}": production targets are blocked by default.`,
    }
  }

  const explicitStaging = env.explicitAllowedStagingId?.trim()
  if (explicitStaging && explicitStaging !== resolvedProjectId) {
    return {
      allowed: false,
      mode: 'blocked',
      projectId: resolvedProjectId,
      databaseId,
      reason: `Rejected project "${resolvedProjectId}": does not match ORYN_STAGING_PROJECT_ID ("${explicitStaging}").`,
    }
  }

  if (!env.serviceAccountProjectId && !explicitStaging) {
    return {
      allowed: false,
      mode: 'blocked',
      projectId: resolvedProjectId,
      databaseId,
      reason:
        'Staging writes require a staging service account JSON (GOOGLE_APPLICATION_CREDENTIALS) or Firestore Emulator.',
    }
  }

  return {
    allowed: true,
    mode: 'staging_service_account',
    projectId: resolvedProjectId,
    databaseId,
    reason: `Verified staging Firebase target "${resolvedProjectId}".`,
  }
}

export interface StoredProfileSnapshot {
  id: string
  exists: boolean
  isSynthetic: boolean
  seedBatchId?: string
  createdAt?: unknown
}

export interface ProfileWriteOperation {
  docId: string
  action: 'create' | 'idempotent_update' | 'skipped_real_user_protected'
  payload: Record<string, unknown>
}

export interface FirestoreSeedAdapter {
  getProfileSnapshots(docIds: string[]): Promise<StoredProfileSnapshot[]>
  querySyntheticBatchIds(seedBatchId: string): Promise<StoredProfileSnapshot[]>
  commitUpserts(ops: ProfileWriteOperation[]): Promise<number>
  commitBatchDeletes(docIds: string[]): Promise<number>
  saveBatchHistory?(record: SeedBatchRecord): Promise<void>
}

export interface SeedExecutionReport {
  dryRun: boolean
  status: 'dry_run' | 'committed' | 'rejected' | 'validation_failed'
  target: TargetSafetyCheck
  createdCount: number
  updatedCount: number
  skippedRealUserCount: number
  writeOperationsExecuted: number
  protectedRealUserIds: string[]
  validationErrorCount: number
  message: string
}

export function buildFirestoreProfilePayload(
  profile: SyntheticDiscoveryProfile,
  existingCreatedAt: unknown,
  serverTimestampToken: unknown
): Record<string, unknown> {
  return {
    userId: profile.userId,
    displayName: profile.displayName,
    age: profile.age,
    dateOfBirthIso: profile.dateOfBirthIso,
    gender: profile.gender,
    interestedIn: profile.interestedIn,
    maritalStatus: profile.maritalStatus,
    bio: profile.bio,
    faith: profile.faith,
    faithBranch: profile.faithBranch,
    schoolOfThought: profile.schoolOfThought,
    practiceLevel: profile.practiceLevel,
    dietaryLiving: profile.dietaryLiving,
    reflectionHabit: profile.reflectionHabit,
    customFaithWriteIn: profile.customFaithWriteIn,
    heightCm: profile.heightCm,
    fitnessRhythm: profile.fitnessRhythm,
    heritage: profile.heritage,
    primaryNationality: profile.primaryNationality,
    dualNationality: profile.dualNationality,
    hometown: profile.hometown,
    occupation: profile.occupation,
    companyOrStudio: profile.companyOrStudio,
    education: profile.education,
    almaMater: profile.almaMater,
    cityName: profile.cityName,
    neighborhoodName: profile.neighborhoodName,
    latitude: profile.latitude,
    longitude: profile.longitude,
    lifestyleTags: profile.lifestyleTags,
    promptQuestion: profile.promptQuestion,
    promptAnswer: profile.promptAnswer,
    secondaryPromptQuestion: profile.secondaryPromptQuestion,
    secondaryPromptAnswer: profile.secondaryPromptAnswer,
    voiceIntroLabel: profile.voiceIntroLabel,
    voiceIntroSeconds: profile.voiceIntroSeconds,
    photoUrl: profile.photoUrl,
    // Mandatory safety invariant: never claim genuine identity verification
    phoneVerified: false,
    photoVerified: false,
    idVerified: false,
    discoverable: profile.discoverable,
    compatibilityHighlights: profile.compatibilityHighlights,
    languages: profile.languages,
    isSynthetic: true,
    seedBatchId: profile.seedBatchId,
    syntheticScenario: profile.syntheticScenario,
    createdAt: existingCreatedAt ?? serverTimestampToken,
    updatedAt: serverTimestampToken,
  }
}

export async function executeSeedPlan(params: {
  profiles: SyntheticDiscoveryProfile[]
  dryRun: boolean
  target: TargetSafetyCheck
  adapter: FirestoreSeedAdapter | null
  serverTimestampToken: unknown
}): Promise<SeedExecutionReport> {
  const validationErrors = validateSyntheticBatch(params.profiles)
  if (validationErrors.length > 0) {
    return {
      dryRun: params.dryRun,
      status: 'validation_failed',
      target: params.target,
      createdCount: 0,
      updatedCount: 0,
      skippedRealUserCount: 0,
      writeOperationsExecuted: 0,
      protectedRealUserIds: [],
      validationErrorCount: validationErrors.length,
      message: `Blocked: ${validationErrors.length} validation error(s) must be resolved before ${params.dryRun ? 'dry-run' : 'seeding'}.`,
    }
  }

  if (!params.dryRun && !params.target.allowed) {
    return {
      dryRun: false,
      status: 'rejected',
      target: params.target,
      createdCount: 0,
      updatedCount: 0,
      skippedRealUserCount: 0,
      writeOperationsExecuted: 0,
      protectedRealUserIds: [],
      validationErrorCount: 0,
      message: params.target.reason,
    }
  }

  const docIds = params.profiles.map((p) => p.userId)
  const existingSnaps: StoredProfileSnapshot[] = params.adapter
    ? await params.adapter.getProfileSnapshots(docIds)
    : docIds.map((id): StoredProfileSnapshot => ({ id, exists: false, isSynthetic: false }))
  const snapMap = new Map<string, StoredProfileSnapshot>(existingSnaps.map((s) => [s.id, s]))

  let createdCount = 0
  let updatedCount = 0
  let skippedRealUserCount = 0
  const protectedRealUserIds: string[] = []
  const writeOps: ProfileWriteOperation[] = []

  for (const profile of params.profiles) {
    const existing = snapMap.get(profile.userId)
    if (existing?.exists && existing.isSynthetic !== true) {
      skippedRealUserCount++
      protectedRealUserIds.push(profile.userId)
      continue
    }

    const action = existing?.exists ? 'idempotent_update' : 'create'
    if (action === 'create') createdCount++
    else updatedCount++

    writeOps.push({
      docId: profile.userId,
      action,
      payload: buildFirestoreProfilePayload(
        profile,
        existing?.exists ? existing.createdAt : null,
        params.serverTimestampToken
      ),
    })
  }

  if (params.dryRun) {
    return {
      dryRun: true,
      status: 'dry_run',
      target: params.target,
      createdCount,
      updatedCount,
      skippedRealUserCount,
      writeOperationsExecuted: 0,
      protectedRealUserIds,
      validationErrorCount: 0,
      message: `Dry-run completed with 0 Firestore writes: ${createdCount} create(s), ${updatedCount} idempotent update(s), ${skippedRealUserCount} protected real user(s).`,
    }
  }

  if (!params.adapter) {
    return {
      dryRun: false,
      status: 'rejected',
      target: params.target,
      createdCount: 0,
      updatedCount: 0,
      skippedRealUserCount,
      writeOperationsExecuted: 0,
      protectedRealUserIds,
      validationErrorCount: 0,
      message: params.target.reason,
    }
  }

  const committedCount = await params.adapter.commitUpserts(writeOps)
  return {
    dryRun: false,
    status: 'committed',
    target: params.target,
    createdCount,
    updatedCount,
    skippedRealUserCount,
    writeOperationsExecuted: committedCount,
    protectedRealUserIds,
    validationErrorCount: 0,
    message: `Committed ${committedCount} synthetic profile(s) to staging /profiles (${createdCount} new, ${updatedCount} idempotent updates).`,
  }
}

export async function executeBatchPurge(params: {
  seedBatchId: string
  target: TargetSafetyCheck
  adapter: FirestoreSeedAdapter | null
}): Promise<{
  status: 'purged' | 'rejected'
  deletedCount: number
  skippedNonMatchingCount: number
  message: string
}> {
  if (!params.target.allowed || !params.adapter) {
    return {
      status: 'rejected',
      deletedCount: 0,
      skippedNonMatchingCount: 0,
      message: params.target.reason,
    }
  }

  const candidates = await params.adapter.querySyntheticBatchIds(params.seedBatchId)
  const eligibleIds: string[] = []
  let skippedNonMatchingCount = 0

  for (const snap of candidates) {
    if (
      snap.exists &&
      snap.isSynthetic === true &&
      snap.seedBatchId === params.seedBatchId
    ) {
      eligibleIds.push(snap.id)
    } else {
      skippedNonMatchingCount++
    }
  }

  const deletedCount =
    eligibleIds.length > 0 ? await params.adapter.commitBatchDeletes(eligibleIds) : 0

  return {
    status: 'purged',
    deletedCount,
    skippedNonMatchingCount,
    message: `Purged ${deletedCount} synthetic profile(s) for batch "${params.seedBatchId}" (${skippedNonMatchingCount} non-matching/real records untouched).`,
  }
}
