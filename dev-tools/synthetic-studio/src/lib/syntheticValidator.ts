import {
  ORYN_FAITH_TAXONOMY,
  ScenarioCheckOutcome,
  SyntheticDiscoveryProfile,
  ValidationIssue,
  evaluateCompatibilityScore,
  evaluateGenderMatch,
  expectedPreferredGenders,
  haversineKm,
  isGenderCompatible,
} from './orynSchema'

const CONTACT_EMAIL_REGEX = /[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}/i
const PHONE_NUMBER_REGEX = /(?:\+?\d[\d\s\-()]{6,}\d)/
const URL_REGEX = /https?:\/\/|www\./i

export function validateSyntheticBatch(
  profiles: SyntheticDiscoveryProfile[]
): ValidationIssue[] {
  const issues: ValidationIssue[] = []
  const seenIds = new Set<string>()
  const seenNames = new Set<string>()

  for (const p of profiles) {
    const addIssue = (field: string, message: string) => {
      issues.push({
        profileId: p.userId,
        displayName: p.displayName,
        field,
        message,
      })
    }

    if (!p.userId || !/^[a-zA-Z0-9_-]{4,128}$/.test(p.userId)) {
      addIssue('userId', 'Synthetic ID must match ^[a-zA-Z0-9_-]{4,128}$.')
    }
    if (seenIds.has(p.userId)) {
      addIssue('userId', `Duplicate synthetic userId detected: ${p.userId}`)
    }
    seenIds.add(p.userId)

    const cleanName = p.displayName.trim()
    if (!cleanName || cleanName.length > 60) {
      addIssue('displayName', 'Display name must be between 1 and 60 characters.')
    }
    const nameKey = cleanName.toLowerCase()
    if (seenNames.has(nameKey)) {
      addIssue('displayName', `Duplicate displayName detected: ${p.displayName}`)
    }
    seenNames.add(nameKey)

    if (!Number.isInteger(p.age) || p.age < 18 || p.age > 77) {
      addIssue('age', `Age ${p.age} is outside allowed adult bounds (18..77).`)
    }

    if (p.gender !== 'Man' && p.gender !== 'Woman') {
      addIssue('gender', `Gender must be Man or Woman; received "${p.gender}".`)
    } else {
      const expected = expectedPreferredGenders(p.gender)
      if (
        p.interestedIn.length !== 1 ||
        p.interestedIn[0] !== expected[0]
      ) {
        addIssue(
          'interestedIn',
          `Gender rule violated: ${p.gender} must have interestedIn=[${expected[0]}].`
        )
      }
      if (evaluateGenderMatch(p.gender, expected[0]) !== 1) {
        addIssue('interestedIn', 'Binary GenderMatch rule returned 0 for preferred target.')
      }
    }

    // Critical invariant: synthetic profiles must NEVER claim genuine identity verification
    if (p.idVerified || p.photoVerified || p.phoneVerified) {
      addIssue(
        'verification',
        'Synthetic users must never claim genuine identity verification (idVerified, photoVerified, phoneVerified must all be false).'
      )
    }

    if (p.isSynthetic !== true) {
      addIssue('isSynthetic', 'isSynthetic must strictly equal true.')
    }
    if (!p.seedBatchId || !/^[a-zA-Z0-9_-]{3,80}$/.test(p.seedBatchId)) {
      addIssue('seedBatchId', 'seedBatchId must be non-blank alphanumeric/hyphen/underscore.')
    }

    if (!p.bio || p.bio.trim().length < 20 || p.bio.length > 500) {
      addIssue('bio', 'Bio must be between 20 and 500 characters.')
    }
    if (!p.promptAnswer || p.promptAnswer.length > 400) {
      addIssue('promptAnswer', 'Prompt answer must be 1..400 characters.')
    }
    if (p.lifestyleTags.length < 2 || p.lifestyleTags.length > 12) {
      addIssue('lifestyleTags', 'Profile must include 2..12 lifestyle tags.')
    }

    if (
      p.latitude < -90 ||
      p.latitude > 90 ||
      p.longitude < -180 ||
      p.longitude > 180
    ) {
      addIssue('coordinates', 'Latitude/longitude out of bounds.')
    }
    if (!p.cityName || p.cityName.length > 100) {
      addIssue('cityName', 'cityName must be 1..100 characters.')
    }

    const faithConfig = ORYN_FAITH_TAXONOMY[p.faith]
    if (!faithConfig) {
      addIssue('faith', `Unknown faith taxonomy root: ${p.faith}`)
    } else {
      const schools = faithConfig.branches[p.faithBranch]
      if (!schools || !schools.includes(p.schoolOfThought)) {
        addIssue(
          'faithTaxonomy',
          `Invalid 3-tier faith path: ${p.faith} > ${p.faithBranch} > ${p.schoolOfThought}`
        )
      }
    }

    // Ensure zero personal contact info or real-world URLs
    const textFields = [
      p.displayName,
      p.bio,
      p.promptAnswer,
      p.secondaryPromptAnswer,
      p.occupation,
      p.companyOrStudio,
      p.hometown,
    ].join(' ')
    if (
      CONTACT_EMAIL_REGEX.test(textFields) ||
      PHONE_NUMBER_REGEX.test(textFields) ||
      URL_REGEX.test(textFields)
    ) {
      addIssue(
        'privacy',
        'Synthetic text must not contain email addresses, phone numbers, or external URLs.'
      )
    }

    if (p.preferredAgeMin < 18 || p.preferredAgeMax > 77 || p.preferredAgeMin > p.preferredAgeMax) {
      addIssue('preferredAge', 'Internal age preference window must lie within 18..77.')
    }
  }

  return issues
}

/**
 * Evaluates automated expected outcomes across all 9 required compatibility test scenarios
 * using Oryn's binary GenderMatch(A, B) gate, age/distance/faith filters, and scoring rules.
 */
export function verifyScenarioOutcomes(
  profiles: SyntheticDiscoveryProfile[]
): ScenarioCheckOutcome[] {
  const byScenario = (id: SyntheticDiscoveryProfile['syntheticScenario']) =>
    profiles.filter((p) => p.syntheticScenario === id)

  // Baseline Marylebone London seeker (Woman, 29, Muslim/Sunni, age window 25..38, 50km)
  const baselineSeeker: SyntheticDiscoveryProfile = {
    ...(profiles.find((p) => p.gender === 'Woman' && p.syntheticScenario === 'high_compatibility') ??
      profiles[0]),
    userId: 'scenario_anchor_woman',
    displayName: 'Scenario Anchor',
    age: 29,
    gender: 'Woman',
    interestedIn: ['Man'],
    maritalStatus: 'Single',
    faith: 'Muslim',
    faithBranch: 'Sunni',
    schoolOfThought: 'Hanafi',
    practiceLevel: 'Practicing Regularly',
    dietaryLiving: 'Halal / Conscious Dining',
    cityName: 'London',
    neighborhoodName: 'Marylebone',
    latitude: 51.5203,
    longitude: -0.1554,
    lifestyleTags: ['Architecture', 'Quiet Mornings', 'Tea Rituals', 'Bookshops', 'Community Service'],
    preferredAgeMin: 25,
    preferredAgeMax: 38,
    preferredMaxDistanceKm: 50,
  }

  const outcomes: ScenarioCheckOutcome[] = []

  // 1. High Compatibility
  const highPool = byScenario('high_compatibility')
  const highMatches = highPool.filter(
    (c) =>
      isGenderCompatible(baselineSeeker, c) &&
      c.age >= baselineSeeker.preferredAgeMin &&
      c.age <= baselineSeeker.preferredAgeMax &&
      haversineKm(baselineSeeker.latitude, baselineSeeker.longitude, c.latitude, c.longitude) <=
        baselineSeeker.preferredMaxDistanceKm
  )
  const highTopScore = highMatches.reduce(
    (max, c) => Math.max(max, evaluateCompatibilityScore(baselineSeeker, c).scorePercent),
    0
  )
  outcomes.push({
    scenarioId: 'high_compatibility',
    label: '1. Highly compatible users',
    description: 'Shared worldview, 3+ lifestyle tags, nearby Marylebone/London radius, aligned age.',
    candidateCount: highPool.length,
    passed: highMatches.length >= 1 && highTopScore >= 88,
    expectedOutcome: 'Eligible candidate(s) with score >= 88%',
    observedOutcome: `${highMatches.length} eligible, peak score ${highTopScore}%`,
  })

  // 2. Moderate Compatibility
  const modPool = byScenario('moderate_compatibility')
  const modMale = modPool.find((c) => isGenderCompatible(baselineSeeker, c))
  const modScore = modMale ? evaluateCompatibilityScore(baselineSeeker, modMale).scorePercent : 0
  outcomes.push({
    scenarioId: 'moderate_compatibility',
    label: '2. Moderately compatible users',
    description: 'Partial tag overlap or adjacent worldview within regional distance.',
    candidateCount: modPool.length,
    passed: Boolean(modMale) && modScore >= 75 && modScore <= 89,
    expectedOutcome: 'Eligible candidate scoring in 75%–89% band',
    observedOutcome: modMale ? `Score ${modScore}% (${modMale.displayName})` : 'No match',
  })

  // 3. Low Compatibility
  const lowPool = byScenario('low_compatibility')
  const lowMale = lowPool.find((c) => isGenderCompatible(baselineSeeker, c))
  const lowEval = lowMale ? evaluateCompatibilityScore(baselineSeeker, lowMale) : null
  outcomes.push({
    scenarioId: 'low_compatibility',
    label: '3. Low compatibility users',
    description: 'Divergent worldview, zero shared tags, outside nearby 15km bonus.',
    candidateCount: lowPool.length,
    passed: Boolean(lowEval) && lowEval!.scorePercent <= 80 && lowEval!.sharedTags.length === 0,
    expectedOutcome: 'Zero shared tags and score <= 80%',
    observedOutcome: lowEval
      ? `Score ${lowEval.scorePercent}%, sharedTags=${lowEval.sharedTags.length}`
      : 'No candidate',
  })

  // 4. Incompatible Age Preferences
  const agePool = byScenario('incompatible_age')
  const ageFilteredOut = agePool.filter(
    (c) =>
      isGenderCompatible(baselineSeeker, c) &&
      (c.age < baselineSeeker.preferredAgeMin || c.age > baselineSeeker.preferredAgeMax)
  )
  outcomes.push({
    scenarioId: 'incompatible_age',
    label: '4. Incompatible age preferences',
    description: 'Edge-age adults (18–21 and 58–77) outside standard 25–38 age window.',
    candidateCount: agePool.length,
    passed: agePool.length >= 2 && ageFilteredOut.length >= 1,
    expectedOutcome: 'Rejected by age filter (outside 25..38)',
    observedOutcome: `${ageFilteredOut.length} candidate(s) cleanly excluded by age bounds`,
  })

  // 5. Incompatible Relationship Goals
  const goalPool = byScenario('incompatible_relationship_goals')
  const goalDifferent = goalPool.filter((c) => c.maritalStatus !== baselineSeeker.maritalStatus)
  outcomes.push({
    scenarioId: 'incompatible_relationship_goals',
    label: '5. Incompatible relationship goals',
    description: 'Contrasting life chapters (Widowed / Previously Partnered vs Single cohort).',
    candidateCount: goalPool.length,
    passed: goalPool.length >= 2 && goalDifferent.length >= 2,
    expectedOutcome: 'Distinct maritalStatus / goal cues present for goal-mismatch tests',
    observedOutcome: `${goalDifferent.length} profiles carry contrasting life chapters`,
  })

  // 6. Different Interests
  const diffIntPool = byScenario('divergent_interests')
  const zeroOverlap = diffIntPool.filter(
    (c) => evaluateCompatibilityScore(baselineSeeker, c).sharedTags.length === 0
  )
  outcomes.push({
    scenarioId: 'divergent_interests',
    label: '6. Different interests',
    description: 'Disjoint outdoor/technical hobbies with zero shared tags.',
    candidateCount: diffIntPool.length,
    passed: diffIntPool.length >= 2 && zeroOverlap.length === diffIntPool.length,
    expectedOutcome: '0 shared lifestyleTags across entire scenario cohort',
    observedOutcome: `${zeroOverlap.length}/${diffIntPool.length} have 0 shared tags`,
  })

  // 7. Different Lifestyle Preferences
  const diffLifePool = byScenario('divergent_lifestyle')
  const diffLifestyle = diffLifePool.filter(
    (c) =>
      c.dietaryLiving !== baselineSeeker.dietaryLiving &&
      c.practiceLevel !== baselineSeeker.practiceLevel
  )
  outcomes.push({
    scenarioId: 'divergent_lifestyle',
    label: '7. Different lifestyle preferences',
    description: 'Contrasting dietaryLiving, fitnessRhythm, and practice cadence.',
    candidateCount: diffLifePool.length,
    passed: diffLifestyle.length >= 2,
    expectedOutcome: 'Contrasting dietaryLiving and practiceLevel fields',
    observedOutcome: `${diffLifestyle.length} profiles diverge on diet & cadence`,
  })

  // 8. No Eligible Candidates
  const isolatedPool = byScenario('no_eligible_candidates')
  const isolatedSeeker = isolatedPool[0]
  const eligibleForIsolated = isolatedSeeker
    ? profiles.filter(
        (c) =>
          c.userId !== isolatedSeeker.userId &&
          isGenderCompatible(isolatedSeeker, c) &&
          c.age >= isolatedSeeker.preferredAgeMin &&
          c.age <= isolatedSeeker.preferredAgeMax &&
          haversineKm(isolatedSeeker.latitude, isolatedSeeker.longitude, c.latitude, c.longitude) <=
            isolatedSeeker.preferredMaxDistanceKm
      )
    : []
  outcomes.push({
    scenarioId: 'no_eligible_candidates',
    label: '8. No eligible candidates',
    description: 'Geographically isolated / strict preference persona yielding 0 eligible candidates.',
    candidateCount: isolatedPool.length,
    passed: isolatedPool.length >= 1 && eligibleForIsolated.length === 0,
    expectedOutcome: '0 eligible candidates returned by filter',
    observedOutcome: `${eligibleForIsolated.length} eligible candidates found`,
  })

  // 9. Asymmetric Mutual Preferences
  const asymPool = byScenario('asymmetric_mutual_preferences')
  const asymWoman = asymPool.find((p) => p.gender === 'Woman')
  const asymMan = asymPool.find((p) => p.gender === 'Man')
  let asymPassed = false
  let asymObs = 'Missing asymmetric pair'
  if (asymWoman && asymMan) {
    const dist = haversineKm(asymWoman.latitude, asymWoman.longitude, asymMan.latitude, asymMan.longitude)
    const manMatchesWomansFilter =
      isGenderCompatible(asymWoman, asymMan) &&
      asymMan.age >= asymWoman.preferredAgeMin &&
      asymMan.age <= asymWoman.preferredAgeMax &&
      dist <= asymWoman.preferredMaxDistanceKm
    const womanMatchesMansFilter =
      isGenderCompatible(asymMan, asymWoman) &&
      asymWoman.age >= asymMan.preferredAgeMin &&
      asymWoman.age <= asymMan.preferredAgeMax &&
      dist <= asymMan.preferredMaxDistanceKm
    asymPassed = manMatchesWomansFilter !== womanMatchesMansFilter
    asymObs = `A accepts B=${manMatchesWomansFilter}, B accepts A=${womanMatchesMansFilter}`
  }
  outcomes.push({
    scenarioId: 'asymmetric_mutual_preferences',
    label: '9. Asymmetric mutual preferences',
    description: 'Pair where Profile A accepts Profile B while Profile B excludes Profile A.',
    candidateCount: asymPool.length,
    passed: asymPassed,
    expectedOutcome: 'Strictly one-way eligibility (true / false)',
    observedOutcome: asymObs,
  })

  return outcomes
}
