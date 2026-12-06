import { useState } from 'react'
import { createFileRoute } from '@tanstack/react-router'
import { useServerFn } from '@tanstack/react-start'
import {
  AlertTriangle,
  CheckCircle2,
  Database,
  Eye,
  FlaskConical,
  ShieldAlert,
  Sparkles,
  Trash2,
} from 'lucide-react'
import {
  SeedBatchRecord,
  SyntheticDiscoveryProfile,
  ValidationIssue,
  ScenarioCheckOutcome,
} from '../lib/orynSchema'
import {
  generatePreviewBatchFn,
  getStudioEnvironmentFn,
  executeSeedActionFn,
  purgeSeedBatchFn,
} from '../lib/serverFunctions'
import { SeedExecutionReport } from '../lib/seederCore'

export const Route = createFileRoute('/')({
  loader: async () => await getStudioEnvironmentFn({ data: {} }),
  component: SyntheticStudioDashboard,
})

function SyntheticStudioDashboard() {
  const initialEnv = Route.useLoaderData()

  const runGenerate = useServerFn(generatePreviewBatchFn)
  const runSeedAction = useServerFn(executeSeedActionFn)
  const runPurgeBatch = useServerFn(purgeSeedBatchFn)
  const refreshEnv = useServerFn(getStudioEnvironmentFn)

  const [targetOverride, setTargetOverride] = useState<'staging_service_account' | 'emulator'>(
    initialEnv.target.mode === 'emulator' ? 'emulator' : 'staging_service_account'
  )
  const [targetInfo, setTargetInfo] = useState(initialEnv.target)
  const [batchHistory, setBatchHistory] = useState<SeedBatchRecord[]>(initialEnv.batchHistory)

  const [seedBatchId, setSeedBatchId] = useState('oryn_dev_batch_01')
  const [maleCount, setMaleCount] = useState(50)
  const [femaleCount, setFemaleCount] = useState(50)
  const [minAge, setMinAge] = useState(18)
  const [maxAge, setMaxAge] = useState(77)
  const [generationMode, setGenerationMode] = useState<'gemini_with_fallback' | 'deterministic'>(
    'gemini_with_fallback'
  )

  const [generationStatus, setGenerationStatus] = useState<string>('Idle')
  const [insertionStatus, setInsertionStatus] = useState<string>('Not run')
  const [statusBanner, setStatusBanner] = useState<string | null>(null)
  const [isBusy, setIsBusy] = useState(false)

  const [profiles, setProfiles] = useState<SyntheticDiscoveryProfile[]>([])
  const [validationErrors, setValidationErrors] = useState<ValidationIssue[]>([])
  const [scenarioOutcomes, setScenarioOutcomes] = useState<ScenarioCheckOutcome[]>([])
  const [currentBatchRecord, setCurrentBatchRecord] = useState<SeedBatchRecord | null>(null)
  const [lastReport, setLastReport] = useState<SeedExecutionReport | null>(null)

  const [genderFilter, setGenderFilter] = useState<'ALL' | 'Man' | 'Woman'>('ALL')
  const [scenarioFilter, setScenarioFilter] = useState<string>('ALL')
  const [searchQuery, setSearchQuery] = useState('')
  const [inspectedProfile, setInspectedProfile] = useState<SyntheticDiscoveryProfile | null>(null)

  const totalCount = profiles.length
  const currentMaleCount = profiles.filter((p) => p.gender === 'Man').length
  const currentFemaleCount = profiles.filter((p) => p.gender === 'Woman').length

  const handleTargetSwitch = async (next: 'staging_service_account' | 'emulator') => {
    setTargetOverride(next)
    try {
      const env = await refreshEnv({ data: { targetOverride: next } })
      setTargetInfo(env.target)
      setBatchHistory(env.batchHistory)
    } catch (e) {
      setStatusBanner(e instanceof Error ? e.message : 'Unable to check target configuration.')
    }
  }

  const handleGeneratePreview = async () => {
    setIsBusy(true)
    setGenerationStatus('Generating...')
    setInsertionStatus('Pending Preview')
    setLastReport(null)
    try {
      const res = await runGenerate({
        data: {
          seedBatchId,
          maleCount,
          femaleCount,
          minAge,
          maxAge,
          mode: generationMode,
          targetOverride,
        },
      })
      setProfiles(res.profiles)
      setValidationErrors(res.validationErrors)
      setScenarioOutcomes(res.scenarioOutcomes)
      setCurrentBatchRecord(res.batchRecord)
      setGenerationStatus(
        res.resolvedProvider === 'gemini'
          ? 'Ready (Gemini AI)'
          : res.resolvedProvider === 'deterministic_fallback'
            ? 'Ready (Fallback)'
            : 'Ready (Deterministic)'
      )
      setStatusBanner(res.generationNotes)
    } catch (e) {
      setGenerationStatus('Failed')
      setStatusBanner(e instanceof Error ? e.message : 'Generation failed.')
    } finally {
      setIsBusy(false)
    }
  }

  const handleSeedExecution = async (dryRun: boolean) => {
    if (!currentBatchRecord || profiles.length === 0) return
    setIsBusy(true)
    setInsertionStatus(dryRun ? 'Running Dry-Run...' : 'Writing Staging /profiles...')
    try {
      const res = await runSeedAction({
        data: {
          profiles,
          dryRun,
          batchRecord: currentBatchRecord,
          targetOverride,
        },
      })
      setLastReport(res.report)
      setBatchHistory(res.batchHistory)
      setInsertionStatus(
        res.report.status === 'dry_run'
          ? 'Dry Run Passed (0 writes)'
          : res.report.status === 'committed'
            ? `Committed (${res.report.writeOperationsExecuted} docs)`
            : res.report.status === 'rejected'
              ? 'Blocked by Target Guard'
              : 'Blocked (Validation Errors)'
      )
      setStatusBanner(res.report.message)
    } catch (e) {
      setInsertionStatus('Error')
      setStatusBanner(e instanceof Error ? e.message : 'Firestore seeding failed.')
    } finally {
      setIsBusy(false)
    }
  }

  const handlePurgeBatch = async (batchIdToPurge: string) => {
    setIsBusy(true)
    try {
      const res = await runPurgeBatch({
        data: { seedBatchId: batchIdToPurge, targetOverride },
      })
      setBatchHistory(res.batchHistory)
      setInsertionStatus(
        res.status === 'purged'
          ? `Purged ${res.deletedCount} synthetic docs`
          : 'Purge Blocked'
      )
      setStatusBanner(res.message)
    } catch (e) {
      setStatusBanner(e instanceof Error ? e.message : 'Purge failed.')
    } finally {
      setIsBusy(false)
    }
  }

  const filteredProfiles = profiles.filter((p) => {
    if (genderFilter !== 'ALL' && p.gender !== genderFilter) return false
    if (scenarioFilter !== 'ALL' && p.syntheticScenario !== scenarioFilter) return false
    if (searchQuery.trim()) {
      const q = searchQuery.toLowerCase()
      const hay = `${p.displayName} ${p.cityName} ${p.faith} ${p.occupation} ${p.userId}`.toLowerCase()
      if (!hay.includes(q)) return false
    }
    return true
  })

  return (
    <div className="studio-shell">
      <header className="studio-header">
        <div>
          <p className="studio-eyebrow">ORYN INTERNAL DEV TOOLING • SYNTHETIC PROFILE STUDIO</p>
          <h1 className="studio-title">Synthetic User Generator</h1>
          <p className="studio-subtitle">
            Generates schema-faithful adult <span className="mono">/profiles</span> test cohorts (
            <span className="mono">isSynthetic=true</span>, <span className="mono">idVerified=false</span>),
            verifies all 9 compatibility scenarios, and seeds staging Firestore via Admin SDK.
          </p>
        </div>
        <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'flex-end', gap: 8 }}>
          <span className={`badge-pill ${targetInfo.allowed ? 'badge-sage' : 'badge-amber'}`}>
            {targetInfo.allowed ? <CheckCircle2 size={14} /> : <ShieldAlert size={14} />}
            {targetInfo.mode === 'emulator'
              ? 'Firestore Emulator'
              : targetInfo.allowed
                ? `Staging: ${targetInfo.projectId}`
                : 'Staging Credentials Required (Safe Blocked)'}
          </span>
          <span className="badge-pill badge-linen mono" style={{ fontSize: 11 }}>
            DB: {targetInfo.databaseId}
          </span>
        </div>
      </header>

      {/* Dashboard Metrics Strip */}
      <section className="kpi-grid" aria-label="Dashboard Summary Metrics">
        <div className="kpi-card">
          <div className="kpi-label">Total Generated</div>
          <div className="kpi-value">{totalCount}</div>
          <div className="kpi-meta">Target /profiles only</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Male Users (Man)</div>
          <div className="kpi-value">{currentMaleCount}</div>
          <div className="kpi-meta mono">interestedIn=[Woman]</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Female Users (Woman)</div>
          <div className="kpi-value">{currentFemaleCount}</div>
          <div className="kpi-meta mono">interestedIn=[Man]</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Generation Status</div>
          <div className="kpi-value" style={{ fontSize: 20 }}>{generationStatus}</div>
          <div className="kpi-meta">Gemini w/ fallback</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Firestore Status</div>
          <div className="kpi-value" style={{ fontSize: 20 }}>{insertionStatus}</div>
          <div className="kpi-meta">{lastReport ? `${lastReport.skippedRealUserCount} real skipped` : 'Dry-run ready'}</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Validation Errors</div>
          <div
            className="kpi-value"
            style={{ color: validationErrors.length > 0 ? 'var(--oryn-crimson)' : 'var(--oryn-sage)' }}
          >
            {validationErrors.length}
          </div>
          <div className="kpi-meta">Zero PII & unverified checks</div>
        </div>
      </section>

      {statusBanner && (
        <div
          className="panel-card"
          style={{
            marginBottom: 18,
            padding: '12px 16px',
            background: targetInfo.allowed || lastReport?.status !== 'rejected'
              ? 'var(--oryn-linen)'
              : 'var(--oryn-amber-soft)',
          }}
        >
          <strong style={{ fontSize: 13 }}>Status: </strong>
          <span style={{ fontSize: 13 }}>{statusBanner}</span>
        </div>
      )}

      {/* Configuration & Batch History */}
      <div className="workspace-grid">
        <section className="panel-card">
          <h2 className="panel-heading">Batch Generator & Staging Controls</h2>
          <p className="panel-caption">
            Defaults generate 50 male + 50 female adult profiles (18–77) covering all 9 testing scenarios.
          </p>

          <div className="form-grid">
            <div>
              <label className="field-label" htmlFor="batchId">Deterministic seedBatchId</label>
              <input
                id="batchId"
                className="field-input mono"
                value={seedBatchId}
                onChange={(e) => setSeedBatchId(e.target.value)}
              />
            </div>
            <div>
              <label className="field-label" htmlFor="targetMode">Firebase Target Environment</label>
              <select
                id="targetMode"
                className="field-select"
                value={targetOverride}
                onChange={(e) =>
                  handleTargetSwitch(e.target.value as 'staging_service_account' | 'emulator')
                }
              >
                <option value="staging_service_account">Staging Firebase (Service Account JSON)</option>
                <option value="emulator">Local Firestore Emulator (127.0.0.1:8085)</option>
              </select>
            </div>
            <div>
              <label className="field-label" htmlFor="maleCount">Male Profiles (Man → Woman)</label>
              <input
                id="maleCount"
                type="number"
                min={0}
                max={250}
                className="field-input"
                value={maleCount}
                onChange={(e) => setMaleCount(Number(e.target.value) || 0)}
              />
            </div>
            <div>
              <label className="field-label" htmlFor="femaleCount">Female Profiles (Woman → Man)</label>
              <input
                id="femaleCount"
                type="number"
                min={0}
                max={250}
                className="field-input"
                value={femaleCount}
                onChange={(e) => setFemaleCount(Number(e.target.value) || 0)}
              />
            </div>
            <div>
              <label className="field-label" htmlFor="minAge">Minimum Age (18+)</label>
              <input
                id="minAge"
                type="number"
                min={18}
                max={77}
                className="field-input"
                value={minAge}
                onChange={(e) => setMinAge(Number(e.target.value) || 18)}
              />
            </div>
            <div>
              <label className="field-label" htmlFor="maxAge">Maximum Age (≤ 77)</label>
              <input
                id="maxAge"
                type="number"
                min={18}
                max={77}
                className="field-input"
                value={maxAge}
                onChange={(e) => setMaxAge(Number(e.target.value) || 77)}
              />
            </div>
          </div>

          <div style={{ marginBottom: 16 }}>
            <label className="field-label" htmlFor="aiMode">Synthesis Engine (Server-Only)</label>
            <select
              id="aiMode"
              className="field-select"
              value={generationMode}
              onChange={(e) =>
                setGenerationMode(e.target.value as 'gemini_with_fallback' | 'deterministic')
              }
            >
              <option value="gemini_with_fallback">
                Gemini AI on Server with Deterministic Fallback ({initialEnv.geminiConfigured ? 'Key Detected' : 'Using Fallback'})
              </option>
              <option value="deterministic">Deterministic Procedural Generator Only</option>
            </select>
          </div>

          <div className="action-row">
            <button
              className="btn btn-primary"
              disabled={isBusy}
              onClick={handleGeneratePreview}
            >
              <Sparkles size={15} />
              Generate Preview ({maleCount + femaleCount})
            </button>
            <button
              className="btn btn-secondary"
              disabled={isBusy || profiles.length === 0}
              onClick={() => handleSeedExecution(true)}
            >
              <FlaskConical size={15} />
              Dry Run (0 Writes)
            </button>
            <button
              className="btn btn-primary"
              style={{ background: 'var(--oryn-sage)' }}
              disabled={isBusy || profiles.length === 0 || validationErrors.length > 0 || !targetInfo.allowed}
              onClick={() => handleSeedExecution(false)}
            >
              <Database size={15} />
              Insert to Staging /profiles
            </button>
          </div>
        </section>

        {/* Seed Batch History */}
        <section className="panel-card">
          <h2 className="panel-heading">Seed Batch History</h2>
          <p className="panel-caption">
            Purge removes strictly documents matching <span className="mono">isSynthetic == true</span> and <span className="mono">seedBatchId</span>.
          </p>

          {batchHistory.length === 0 ? (
            <div className="scenario-item" style={{ textAlign: 'center', padding: 24 }}>
              <p style={{ margin: 0, color: 'var(--oryn-umber)', fontSize: 13 }}>
                No dry-runs or commits logged yet. Generate a preview and run Dry Run or Commit.
              </p>
            </div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 10, maxHeight: 340, overflowY: 'auto' }}>
              {batchHistory.map((batch) => (
                <div key={batch.seedBatchId} className="scenario-item" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10 }}>
                  <div>
                    <div className="mono" style={{ fontSize: 13, fontWeight: 600 }}>{batch.seedBatchId}</div>
                    <div style={{ fontSize: 12, color: 'var(--oryn-umber)', marginTop: 2 }}>
                      {batch.totalCount} total ({batch.maleCount}M / {batch.femaleCount}W) • {batch.resolvedProvider}
                    </div>
                    <div style={{ marginTop: 6, display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                      <span className={`badge-pill ${batch.status === 'committed' ? 'badge-sage' : batch.status === 'purged' ? 'badge-crimson' : 'badge-amber'}`} style={{ padding: '3px 8px', fontSize: 11 }}>
                        {batch.status}
                      </span>
                      <span className="badge-pill badge-linen" style={{ padding: '3px 8px', fontSize: 11 }}>
                        {batch.projectId}
                      </span>
                    </div>
                  </div>
                  <button
                    className="btn btn-danger"
                    disabled={isBusy || !targetInfo.allowed || batch.status === 'purged'}
                    onClick={() => handlePurgeBatch(batch.seedBatchId)}
                    title="Delete only synthetic records in this batch"
                  >
                    <Trash2 size={14} />
                    Purge
                  </button>
                </div>
              ))}
            </div>
          )}
        </section>
      </div>

      {/* Validation Errors */}
      {validationErrors.length > 0 && (
        <section className="panel-card" style={{ marginBottom: 22, borderColor: 'rgba(166,48,48,0.35)' }}>
          <h2 className="panel-heading" style={{ color: 'var(--oryn-crimson)', display: 'flex', alignItems: 'center', gap: 8 }}>
            <AlertTriangle size={20} /> Validation Errors ({validationErrors.length})
          </h2>
          <div className="data-table-wrap" style={{ marginTop: 12 }}>
            <table className="data-table">
              <thead>
                <tr>
                  <th>Profile ID</th>
                  <th>Name</th>
                  <th>Field</th>
                  <th>Issue</th>
                </tr>
              </thead>
              <tbody>
                {validationErrors.slice(0, 25).map((err, i) => (
                  <tr key={`${err.profileId}-${err.field}-${i}`}>
                    <td className="mono">{err.profileId}</td>
                    <td>{err.displayName}</td>
                    <td className="mono">{err.field}</td>
                    <td style={{ color: 'var(--oryn-crimson)' }}>{err.message}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>
      )}

      {/* 9 Automated Compatibility Scenarios */}
      {scenarioOutcomes.length > 0 && (
        <section className="panel-card" style={{ marginBottom: 22 }}>
          <h2 className="panel-heading">Automated Compatibility Scenario Verification (All 9 Cases)</h2>
          <p className="panel-caption">
            Evaluated against ORYN binary <span className="mono">GenderMatch(A, B)</span> and scoring rules before Firestore insertion.
          </p>
          <div className="scenario-grid">
            {scenarioOutcomes.map((sc) => (
              <div key={sc.scenarioId} className="scenario-item">
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 6 }}>
                  <strong style={{ fontSize: 13 }}>{sc.label}</strong>
                  <span className={`badge-pill ${sc.passed ? 'badge-sage' : 'badge-crimson'}`} style={{ padding: '2px 8px', fontSize: 11 }}>
                    {sc.passed ? 'PASS' : 'FAIL'}
                  </span>
                </div>
                <p style={{ margin: '0 0 6px', fontSize: 12, color: 'var(--oryn-umber)' }}>{sc.description}</p>
                <div style={{ fontSize: 11, color: 'var(--oryn-taupe)' }}>
                  <strong>Expected:</strong> {sc.expectedOutcome}
                  <br />
                  <strong>Observed:</strong> {sc.observedOutcome} ({sc.candidateCount} seeded)
                </div>
              </div>
            ))}
          </div>
        </section>
      )}

      {/* Profile Preview Table */}
      <section className="panel-card">
        <div style={{ display: 'flex', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'center', gap: 12, marginBottom: 14 }}>
          <div>
            <h2 className="panel-heading">Generated Profile Preview ({filteredProfiles.length})</h2>
            <p className="panel-caption" style={{ marginBottom: 0 }}>
              Every record carries <span className="mono">isSynthetic=true</span> and unverified trust flags (<span className="mono">idVerified=false</span>).
            </p>
          </div>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <input
              className="field-input"
              style={{ width: 200 }}
              placeholder="Search name, city, faith..."
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
            />
            <select
              className="field-select"
              style={{ width: 140 }}
              value={genderFilter}
              onChange={(e) => setGenderFilter(e.target.value as 'ALL' | 'Man' | 'Woman')}
            >
              <option value="ALL">All Genders</option>
              <option value="Man">Man (→ Woman)</option>
              <option value="Woman">Woman (→ Man)</option>
            </select>
            <select
              className="field-select"
              style={{ width: 210 }}
              value={scenarioFilter}
              onChange={(e) => setScenarioFilter(e.target.value)}
            >
              <option value="ALL">All Scenarios</option>
              <option value="high_compatibility">1. High Compatibility</option>
              <option value="moderate_compatibility">2. Moderate Compatibility</option>
              <option value="low_compatibility">3. Low Compatibility</option>
              <option value="incompatible_age">4. Incompatible Age</option>
              <option value="incompatible_relationship_goals">5. Incompatible Goals</option>
              <option value="divergent_interests">6. Different Interests</option>
              <option value="divergent_lifestyle">7. Different Lifestyle</option>
              <option value="no_eligible_candidates">8. Zero Eligible</option>
              <option value="asymmetric_mutual_preferences">9. Asymmetric Mutual</option>
              <option value="general_pool">General Pool</option>
            </select>
          </div>
        </div>

        <div className="data-table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>Synthetic ID</th>
                <th>Profile</th>
                <th>Gender → Pref</th>
                <th>Faith Taxonomy</th>
                <th>City & Languages</th>
                <th>Scenario</th>
                <th>Verified Flags</th>
                <th>Inspect</th>
              </tr>
            </thead>
            <tbody>
              {filteredProfiles.length === 0 ? (
                <tr>
                  <td colSpan={8} style={{ textAlign: 'center', padding: 28, color: 'var(--oryn-umber)' }}>
                    Click <strong>Generate Preview</strong> above to synthesize 50 male + 50 female ORYN profiles.
                  </td>
                </tr>
              ) : (
                filteredProfiles.map((p) => (
                  <tr key={p.userId}>
                    <td className="mono" style={{ fontSize: 12 }}>{p.userId}</td>
                    <td>
                      <strong>{p.displayName}</strong>, {p.age}
                      <div style={{ fontSize: 11, color: 'var(--oryn-taupe)' }}>
                        {p.occupation} • {p.maritalStatus}
                      </div>
                    </td>
                    <td className="mono" style={{ fontSize: 12 }}>
                      {p.gender} → [{p.interestedIn.join(', ')}]
                    </td>
                    <td>
                      {p.faith}
                      <div style={{ fontSize: 11, color: 'var(--oryn-taupe)' }}>
                        {p.faithBranch} • {p.schoolOfThought}
                      </div>
                    </td>
                    <td>
                      {p.neighborhoodName}, {p.cityName}
                      <div style={{ fontSize: 11, color: 'var(--oryn-taupe)' }}>
                        {p.languages.join(', ')}
                      </div>
                    </td>
                    <td>
                      <span className="badge-pill badge-linen" style={{ fontSize: 11, padding: '3px 8px' }}>
                        {p.syntheticScenario}
                      </span>
                    </td>
                    <td className="mono" style={{ fontSize: 11, color: 'var(--oryn-umber)' }}>
                      id:{String(p.idVerified)} photo:{String(p.photoVerified)}
                    </td>
                    <td>
                      <button
                        className="btn btn-secondary"
                        style={{ padding: '5px 10px', fontSize: 12 }}
                        onClick={() => setInspectedProfile(p)}
                      >
                        <Eye size={13} /> View
                      </button>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </section>

      {inspectedProfile && (
        <div className="modal-backdrop" onClick={() => setInspectedProfile(null)}>
          <div className="modal-sheet" onClick={(e) => e.stopPropagation()}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
              <h3 className="panel-heading" style={{ margin: 0 }}>
                {inspectedProfile.displayName}, {inspectedProfile.age} ({inspectedProfile.gender})
              </h3>
              <button className="btn btn-secondary" onClick={() => setInspectedProfile(null)}>
                Close
              </button>
            </div>
            <p style={{ fontSize: 13, color: 'var(--oryn-umber)' }}>{inspectedProfile.bio}</p>
            <p style={{ fontSize: 12, color: 'var(--oryn-taupe)' }}>
              <strong>{inspectedProfile.promptQuestion}</strong> {inspectedProfile.promptAnswer}
            </p>
            <pre className="pre-json mono">{JSON.stringify(inspectedProfile, null, 2)}</pre>
          </div>
        </div>
      )}
    </div>
  )
}
