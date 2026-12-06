import { createServerFn } from '@tanstack/react-start'
import {
  ScenarioCheckOutcome,
  SeedBatchRecord,
  SyntheticDiscoveryProfile,
  ValidationIssue,
} from './orynSchema'
import { generateSyntheticProfiles, GenerateBatchConfig } from './syntheticGenerator'
import { validateSyntheticBatch, verifyScenarioOutcomes } from './syntheticValidator'
import {
  SeedExecutionReport,
  TargetSafetyCheck,
  executeBatchPurge,
  executeSeedPlan,
} from './seederCore'

export interface StudioEnvironmentInfo {
  target: TargetSafetyCheck
  geminiConfigured: boolean
  batchHistory: SeedBatchRecord[]
}

export interface PreviewResponse {
  profiles: SyntheticDiscoveryProfile[]
  totalCount: number
  maleCount: number
  femaleCount: number
  resolvedProvider: 'gemini' | 'deterministic_fallback' | 'deterministic_only'
  generationNotes: string
  validationErrors: ValidationIssue[]
  scenarioOutcomes: ScenarioCheckOutcome[]
  batchRecord: SeedBatchRecord
}

export const getStudioEnvironmentFn = createServerFn({ method: 'GET' })
  .validator((input?: { targetOverride?: 'staging_service_account' | 'emulator' }) => input ?? {})
  .handler(async ({ data }): Promise<StudioEnvironmentInfo> => {
    const admin = await import('./firebaseAdminSeeder.server')
    const target = admin.resolveStagingSafetyCheck(data.targetOverride)
    return {
      target,
      geminiConfigured: Boolean(process.env.GEMINI_API_KEY?.trim()),
      batchHistory: admin.loadLocalBatchHistory(),
    }
  })

export const generatePreviewBatchFn = createServerFn({ method: 'POST' })
  .validator(
    (
      input: GenerateBatchConfig & {
        targetOverride?: 'staging_service_account' | 'emulator'
      }
    ) => input
  )
  .handler(async ({ data }): Promise<PreviewResponse> => {
    const admin = await import('./firebaseAdminSeeder.server')
    const target = admin.resolveStagingSafetyCheck(data.targetOverride)
    const generated = await generateSyntheticProfiles({
      seedBatchId: data.seedBatchId,
      maleCount: Math.max(0, Math.min(250, data.maleCount)),
      femaleCount: Math.max(0, Math.min(250, data.femaleCount)),
      minAge: Math.max(18, Math.min(77, data.minAge)),
      maxAge: Math.max(18, Math.min(77, data.maxAge)),
      mode: data.mode,
    })

    const validationErrors = validateSyntheticBatch(generated.profiles)
    const scenarioOutcomes = verifyScenarioOutcomes(generated.profiles)

    const scenarioCounts: Record<string, number> = {}
    for (const p of generated.profiles) {
      scenarioCounts[p.syntheticScenario] = (scenarioCounts[p.syntheticScenario] ?? 0) + 1
    }

    const maleCount = generated.profiles.filter((p) => p.gender === 'Man').length
    const femaleCount = generated.profiles.filter((p) => p.gender === 'Woman').length
    const now = new Date().toISOString()

    const batchRecord: SeedBatchRecord = {
      seedBatchId: generated.profiles[0]?.seedBatchId ?? data.seedBatchId,
      createdAtIso: now,
      updatedAtIso: now,
      targetMode: target.mode === 'emulator' ? 'emulator' : 'staging_service_account',
      projectId: target.projectId,
      databaseId: target.databaseId,
      generationMode: data.mode,
      resolvedProvider: generated.resolvedProvider,
      totalCount: generated.profiles.length,
      maleCount,
      femaleCount,
      validationErrorCount: validationErrors.length,
      status: 'preview',
      scenarioCounts,
    }

    return {
      profiles: generated.profiles,
      totalCount: generated.profiles.length,
      maleCount,
      femaleCount,
      resolvedProvider: generated.resolvedProvider,
      generationNotes: generated.generationNotes,
      validationErrors,
      scenarioOutcomes,
      batchRecord,
    }
  })

export const executeSeedActionFn = createServerFn({ method: 'POST' })
  .validator(
    (input: {
      profiles: SyntheticDiscoveryProfile[]
      dryRun: boolean
      batchRecord: SeedBatchRecord
      targetOverride?: 'staging_service_account' | 'emulator'
    }) => input
  )
  .handler(
    async ({
      data,
    }): Promise<{ report: SeedExecutionReport; batchHistory: SeedBatchRecord[] }> => {
      const admin = await import('./firebaseAdminSeeder.server')
      const target = admin.resolveStagingSafetyCheck(data.targetOverride)
      const adapter = target.allowed ? admin.createAdminAdapter(target) : null

      const report = await executeSeedPlan({
        profiles: data.profiles,
        dryRun: data.dryRun,
        target,
        adapter,
        serverTimestampToken: admin.getServerTimestampSentinel(),
      })

      let batchHistory = admin.loadLocalBatchHistory()
      if (report.status === 'dry_run' || report.status === 'committed') {
        const updatedRecord: SeedBatchRecord = {
          ...data.batchRecord,
          status: report.status === 'committed' ? 'committed' : 'dry_run',
          updatedAtIso: new Date().toISOString(),
        }
        if (report.status === 'committed' && adapter?.saveBatchHistory) {
          await adapter.saveBatchHistory(updatedRecord)
        }
        batchHistory = admin.upsertLocalBatchHistory(updatedRecord)
      }

      return { report, batchHistory }
    }
  )

export const purgeSeedBatchFn = createServerFn({ method: 'POST' })
  .validator(
    (input: {
      seedBatchId: string
      targetOverride?: 'staging_service_account' | 'emulator'
    }) => input
  )
  .handler(
    async ({
      data,
    }): Promise<{
      status: 'purged' | 'rejected'
      deletedCount: number
      skippedNonMatchingCount: number
      message: string
      batchHistory: SeedBatchRecord[]
    }> => {
      const admin = await import('./firebaseAdminSeeder.server')
      const target = admin.resolveStagingSafetyCheck(data.targetOverride)
      const adapter = target.allowed ? admin.createAdminAdapter(target) : null

      const res = await executeBatchPurge({
        seedBatchId: data.seedBatchId,
        target,
        adapter,
      })

      let batchHistory = admin.loadLocalBatchHistory()
      if (res.status === 'purged') {
        batchHistory = admin.markLocalBatchPurged(data.seedBatchId)
        if (adapter?.saveBatchHistory) {
          const existing = batchHistory.find((b) => b.seedBatchId === data.seedBatchId)
          if (existing) await adapter.saveBatchHistory(existing)
        }
      }

      return { ...res, batchHistory }
    }
  )
