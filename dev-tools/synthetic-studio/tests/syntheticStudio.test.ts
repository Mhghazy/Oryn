import { describe, expect, it } from 'vitest'
import { generateSyntheticProfiles } from '../src/lib/syntheticGenerator'
import { validateSyntheticBatch, verifyScenarioOutcomes } from '../src/lib/syntheticValidator'
import {
  FirestoreSeedAdapter,
  ProfileWriteOperation,
  StoredProfileSnapshot,
  evaluateStagingTargetSafety,
  executeBatchPurge,
  executeSeedPlan,
} from '../src/lib/seederCore'
import { SeedBatchRecord } from '../src/lib/orynSchema'

function createInMemoryAdapter(initialRealDocs: Array<{ id: string; seedBatchId?: string; isSynthetic: boolean }> = []) {
  const store = new Map<string, StoredProfileSnapshot & { payload?: Record<string, unknown> }>()
  for (const d of initialRealDocs) {
    store.set(d.id, {
      id: d.id,
      exists: true,
      isSynthetic: d.isSynthetic,
      seedBatchId: d.seedBatchId,
      createdAt: '2025-01-01T00:00:00Z',
    })
  }
  let writeCommits = 0
  let deleteCommits = 0

  const adapter: FirestoreSeedAdapter = {
    async getProfileSnapshots(docIds) {
      return docIds.map((id) => store.get(id) ?? { id, exists: false, isSynthetic: false })
    },
    async querySyntheticBatchIds(seedBatchId) {
      return [...store.values()].filter((v) => v.isSynthetic && v.seedBatchId === seedBatchId)
    },
    async commitUpserts(ops: ProfileWriteOperation[]) {
      writeCommits++
      for (const op of ops) {
        store.set(op.docId, {
          id: op.docId,
          exists: true,
          isSynthetic: true,
          seedBatchId: String(op.payload.seedBatchId),
          createdAt: op.payload.createdAt,
          payload: op.payload,
        })
      }
      return ops.length
    },
    async commitBatchDeletes(docIds: string[]) {
      deleteCommits++
      for (const id of docIds) store.delete(id)
      return docIds.length
    },
    async saveBatchHistory(_record: SeedBatchRecord) {},
  }

  return {
    adapter,
    store,
    getCounts: () => ({ writeCommits, deleteCommits }),
  }
}

describe('ORYN Synthetic User Generator & Staging Safety', () => {
  it('generates 100 default profiles (50 Man -> Woman, 50 Woman -> Man), ages 18-77, zero genuine verification claims', async () => {
    const res = await generateSyntheticProfiles({
      seedBatchId: 'batch_test_default',
      maleCount: 50,
      femaleCount: 50,
      minAge: 18,
      maxAge: 77,
      mode: 'deterministic',
    })

    expect(res.profiles).toHaveLength(100)
    const men = res.profiles.filter((p) => p.gender === 'Man')
    const women = res.profiles.filter((p) => p.gender === 'Woman')
    expect(men).toHaveLength(50)
    expect(women).toHaveLength(50)

    expect(men.every((m) => m.interestedIn.length === 1 && m.interestedIn[0] === 'Woman')).toBe(true)
    expect(women.every((w) => w.interestedIn.length === 1 && w.interestedIn[0] === 'Man')).toBe(true)
    expect(res.profiles.every((p) => p.age >= 18 && p.age <= 77)).toBe(true)
    expect(
      res.profiles.every(
        (p) => p.idVerified === false && p.photoVerified === false && p.phoneVerified === false && p.isSynthetic === true
      )
    ).toBe(true)

    const errors = validateSyntheticBatch(res.profiles)
    expect(errors).toEqual([])
  })

  it('verifies automated expected outcomes across all 9 compatibility scenarios', async () => {
    const res = await generateSyntheticProfiles({
      seedBatchId: 'batch_scenarios_01',
      maleCount: 50,
      femaleCount: 50,
      minAge: 18,
      maxAge: 77,
      mode: 'deterministic',
    })

    const outcomes = verifyScenarioOutcomes(res.profiles)
    expect(outcomes).toHaveLength(9)
    for (const outcome of outcomes) {
      expect(outcome.passed, `${outcome.label} failed: ${outcome.observedOutcome}`).toBe(true)
    }
  })

  it('performs zero Firestore writes in dry-run mode and supports idempotent re-runs without duplicates', async () => {
    const res = await generateSyntheticProfiles({
      seedBatchId: 'batch_idempotent',
      maleCount: 18,
      femaleCount: 18,
      minAge: 18,
      maxAge: 77,
      mode: 'deterministic',
    })
    const { adapter, store, getCounts } = createInMemoryAdapter()
    const stagingTarget = evaluateStagingTargetSafety({
      serviceAccountProjectId: 'oryn-staging-test',
      explicitAllowedStagingId: 'oryn-staging-test',
    })
    expect(stagingTarget.allowed).toBe(true)

    // Dry run: 0 writes
    const dryReport = await executeSeedPlan({
      profiles: res.profiles,
      dryRun: true,
      target: stagingTarget,
      adapter,
      serverTimestampToken: 'SERVER_TS',
    })
    expect(dryReport.status).toBe('dry_run')
    expect(dryReport.writeOperationsExecuted).toBe(0)
    expect(getCounts().writeCommits).toBe(0)
    expect(store.size).toBe(0)

    // First live commit
    const firstCommit = await executeSeedPlan({
      profiles: res.profiles,
      dryRun: false,
      target: stagingTarget,
      adapter,
      serverTimestampToken: 'SERVER_TS_1',
    })
    expect(firstCommit.status).toBe('committed')
    expect(firstCommit.createdCount).toBe(36)
    expect(store.size).toBe(36)

    // Re-running same batch: updates existing deterministic IDs, 0 duplicates
    const secondCommit = await executeSeedPlan({
      profiles: res.profiles,
      dryRun: false,
      target: stagingTarget,
      adapter,
      serverTimestampToken: 'SERVER_TS_2',
    })
    expect(secondCommit.createdCount).toBe(0)
    expect(secondCommit.updatedCount).toBe(36)
    expect(store.size).toBe(36)
  })

  it('never overwrites or purges real user documents and purges only the requested synthetic batch', async () => {
    const res = await generateSyntheticProfiles({
      seedBatchId: 'batch_alpha',
      maleCount: 5,
      femaleCount: 5,
      minAge: 20,
      maxAge: 50,
      mode: 'deterministic',
    })
    const collidingId = res.profiles[0].userId
    const { adapter, store } = createInMemoryAdapter([
      { id: collidingId, isSynthetic: false }, // Real user colliding on ID
      { id: 'real_user_maya', isSynthetic: false },
      { id: 'syn_other_batch_man_001', isSynthetic: true, seedBatchId: 'batch_beta' },
    ])
    const target = evaluateStagingTargetSafety({ emulatorHost: '127.0.0.1:8085' })

    const report = await executeSeedPlan({
      profiles: res.profiles,
      dryRun: false,
      target,
      adapter,
      serverTimestampToken: 'TS',
    })
    expect(report.skippedRealUserCount).toBe(1)
    expect(report.protectedRealUserIds).toEqual([collidingId])
    expect(store.get(collidingId)?.isSynthetic).toBe(false)

    // Purge only batch_alpha
    const purgeRes = await executeBatchPurge({
      seedBatchId: 'batch_alpha',
      target,
      adapter,
    })
    expect(purgeRes.deletedCount).toBe(9)
    expect(store.has('real_user_maya')).toBe(true)
    expect(store.has(collidingId)).toBe(true)
    expect(store.has('syn_other_batch_man_001')).toBe(true)
  })

  it('rejects production Firebase project targets by default', () => {
    expect(
      evaluateStagingTargetSafety({
        serviceAccountProjectId: 'oryn-prod',
        explicitAllowedStagingId: 'oryn-prod',
      }).allowed
    ).toBe(false)

    expect(
      evaluateStagingTargetSafety({
        serviceAccountProjectId: 'oryn-production-eu',
      }).allowed
    ).toBe(false)

    expect(
      evaluateStagingTargetSafety({
        serviceAccountProjectId: 'gen-lang-client-0154582645',
        blockedProductionIds: ['gen-lang-client-0154582645'],
      }).allowed
    ).toBe(false)

    expect(evaluateStagingTargetSafety({}).allowed).toBe(false)
  })
})
