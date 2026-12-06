export type OrynGender = 'Man' | 'Woman'

export type MaritalStatus = 'Single' | 'Previously Partnered' | 'Widowed'

export type SyntheticScenarioId =
  | 'high_compatibility'
  | 'moderate_compatibility'
  | 'low_compatibility'
  | 'incompatible_age'
  | 'incompatible_relationship_goals'
  | 'divergent_interests'
  | 'divergent_lifestyle'
  | 'no_eligible_candidates'
  | 'asymmetric_mutual_preferences'
  | 'general_pool'

export interface SyntheticDiscoveryProfile {
  // Exact DiscoveryProfile schema fields
  userId: string
  displayName: string
  age: number
  dateOfBirthIso: string
  gender: OrynGender
  interestedIn: OrynGender[]
  maritalStatus: MaritalStatus
  bio: string
  faith: string
  faithBranch: string
  schoolOfThought: string
  practiceLevel: string
  dietaryLiving: string
  reflectionHabit: string
  customFaithWriteIn: string
  heightCm: number
  fitnessRhythm: string
  heritage: string
  primaryNationality: string
  dualNationality: string
  hometown: string
  occupation: string
  companyOrStudio: string
  education: string
  almaMater: string
  cityName: string
  neighborhoodName: string
  latitude: number
  longitude: number
  lifestyleTags: string[]
  promptQuestion: string
  promptAnswer: string
  secondaryPromptQuestion: string
  secondaryPromptAnswer: string
  voiceIntroLabel: string
  voiceIntroSeconds: number
  photoUrl: string
  phoneVerified: false
  photoVerified: false
  idVerified: false
  discoverable: boolean
  compatibilityHighlights: string[]
  // Additive synthetic-only metadata (ignored safely by @IgnoreExtraProperties on Android)
  languages: string[]
  isSynthetic: true
  seedBatchId: string
  syntheticScenario: SyntheticScenarioId
  preferredAgeMin: number
  preferredAgeMax: number
  preferredMaxDistanceKm: number
  createdAtIso: string
}

export interface ValidationIssue {
  profileId: string
  displayName: string
  field: string
  message: string
}

export interface ScenarioCheckOutcome {
  scenarioId: SyntheticScenarioId
  label: string
  description: string
  candidateCount: number
  passed: boolean
  expectedOutcome: string
  observedOutcome: string
}

export interface SeedBatchRecord {
  seedBatchId: string
  createdAtIso: string
  updatedAtIso: string
  targetMode: 'staging_service_account' | 'emulator'
  projectId: string
  databaseId: string
  generationMode: 'gemini_with_fallback' | 'deterministic'
  resolvedProvider: 'gemini' | 'deterministic_fallback' | 'deterministic_only'
  totalCount: number
  maleCount: number
  femaleCount: number
  validationErrorCount: number
  status: 'preview' | 'dry_run' | 'committed' | 'purged'
  scenarioCounts: Record<string, number>
}

// Mirrors OrynFaithCatalog.kt verbatim
export const ORYN_FAITH_TAXONOMY: Record<
  string,
  { branches: Record<string, string[]> }
> = {
  Muslim: {
    branches: {
      Sunni: ['Hanafi', "Shafi'i", 'Maliki', 'Hanbali', 'Balanced / Unaffiliated'],
      Shia: ["Ja'fari", 'Ismaili', 'Zaydi', 'Contemplative'],
      'Sufi / Contemplative': ['Naqshbandi', 'Mevlevi', 'Chishti', 'Universal Reflection'],
      'Non-denominational Muslim': ['Daily Contemplative', 'Values & Service-Led', 'Cultural & Family-Rooted'],
    },
  },
  Christian: {
    branches: {
      Catholic: ['Ignatian Contemplative', 'Franciscan Service', 'Parish Practicing', 'Cultural'],
      Protestant: ['Reformed', 'Methodist', 'Baptist', 'Quaker / Quiet Reflection'],
      Orthodox: ['Eastern Orthodox', 'Oriental Orthodox', 'Traditional Liturgical'],
      Anglican: ['Daily Contemplative', 'Values & Service-Led', 'Cultural & Family-Rooted'],
    },
  },
  Hindu: {
    branches: {
      Vaishnavism: ['Contemplative Bhakti', 'Vedanta Inquiry', 'Daily Sadhana'],
      Shaivism: ['Daily Contemplative', 'Philosophical Inquiry', 'Cultural & Family-Rooted'],
      'Advaita Vedanta': ['Philosophical Inquiry', 'Daily Contemplative', 'Values & Service-Led'],
    },
  },
  Jewish: {
    branches: {
      Conservative: ['Daily Contemplative', 'Cultural & Family-Rooted', 'Values & Service-Led'],
      Reform: ['Values & Service-Led', 'Philosophical Inquiry', 'Cultural & Family-Rooted'],
      'Modern Orthodox': ['Traditional Liturgical', 'Cultural & Family-Rooted'],
    },
  },
  Buddhist: {
    branches: {
      Theravada: ['Daily Contemplative', 'Mindful Presence'],
      Mahayana: ['Zen / Chan', 'Values & Service-Led'],
      'Secular Mindfulness': ['Daily Contemplative', 'Mindful Presence'],
    },
  },
  Sikh: {
    branches: {
      'Khalsa / Amritdhari': ['Values & Service-Led', 'Daily Contemplative'],
      'Values & Seva-Focused': ['Values & Service-Led', 'Cultural & Family-Rooted'],
    },
  },
  Agnostic: {
    branches: {
      'Secular Humanism': ['Stoic Ethics', 'Scientific Rationalism', 'Civic Compassion'],
      Existentialism: ['Creative Meaning', 'Stoic Inquiry', 'Mindful Presence'],
    },
  },
  Atheist: {
    branches: {
      'Secular Humanism': ['Stoic Ethics', 'Scientific Rationalism', 'Civic Compassion'],
      'Scientific Naturalism': ['Philosophical Inquiry', 'Civic Compassion'],
    },
  },
  Spiritual: {
    branches: {
      'Contemplative Living': ['Daily Contemplative', 'Mindful Presence'],
      'Interfaith Roots': ['Universal Reflection', 'Values & Service-Led'],
      'Nature & Mindfulness': ['Mindful Presence', 'Philosophical Inquiry'],
    },
  },
}

export const PRACTICE_CADENCES = [
  'Practicing Regularly',
  'Contemplative & Steady',
  'Moderate & Growing',
  'Philosophical & Values-Focused',
  'Quiet & Personal',
] as const

export const DIETARY_OPTIONS = [
  'Halal / Conscious Dining',
  'Kosher / Mindful',
  'Vegetarian / Plant-Forward',
  'Balanced & Mindful',
  'No Specific Restriction',
] as const

export const REFLECTION_HABITS = [
  'Daily prayers & quiet stillness',
  'Morning reflection & gratitude journal',
  'Weekly community gathering & reading',
  'Mindful walks & contemplative silence',
] as const

export const FITNESS_RHYTHMS = [
  'Active & Grounded',
  'Pilates & Long Walks',
  'Running & Rowing',
  'Mindful Mobility',
] as const

export const LIFESTYLE_TAGS_CORE = [
  'Quiet Mornings',
  'Architecture',
  'Ceramics',
  'Tea Rituals',
  'Bookshops',
  'Nature Walks',
  'Community Service',
  'Chess',
  'Culinary Arts',
  'Travel',
] as const

export const LIFESTYLE_TAGS_DIVERGENT = [
  'Ultramarathon',
  'Deep Sea Freediving',
  'Competitive Motorsport',
  'Astrophotography',
  'Glacier Trekking',
  'Modular Synthesizers',
] as const

export const PROMPT_QUESTIONS = [
  'My non-negotiable on values and intentional life...',
  'Together, we could...',
  "On Sunday mornings, you'll find me...",
] as const

export const SECONDARY_PROMPT_QUESTIONS = [
  'A typical weekend morning looks like...',
  'What brings me peace right now...',
  'I appreciate someone who...',
] as const

export function expectedPreferredGenders(gender: OrynGender): OrynGender[] {
  return gender === 'Man' ? ['Woman'] : ['Man']
}

/**
 * Mirrors OrynCompatibilityEngine.genderMatch(A, B):
 *   1 if normalize(Gender(A)) != normalize(Gender(B)) and both non-blank
 *   0 otherwise
 */
export function evaluateGenderMatch(genderA: string, genderB: string): 0 | 1 {
  const normA = genderA.trim().toLowerCase()
  const normB = genderB.trim().toLowerCase()
  if (!normA || !normB) return 0
  return normA !== normB ? 1 : 0
}

export function isGenderCompatible(
  seeker: Pick<SyntheticDiscoveryProfile, 'gender' | 'interestedIn'>,
  candidate: Pick<SyntheticDiscoveryProfile, 'gender'>
): boolean {
  if (evaluateGenderMatch(seeker.gender, candidate.gender) !== 1) return false
  const candNorm = candidate.gender.trim().toLowerCase()
  return seeker.interestedIn.some((g) => g.trim().toLowerCase() === candNorm)
}

export function haversineKm(
  lat1: number,
  lon1: number,
  lat2: number,
  lon2: number
): number {
  const toRad = (deg: number) => (deg * Math.PI) / 180
  const r = 6371
  const dLat = toRad(lat2 - lat1)
  const dLon = toRad(lon2 - lon1)
  const a =
    Math.sin(dLat / 2) ** 2 +
    Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLon / 2) ** 2
  const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
  return Math.max(1, Math.round(r * c))
}

export function evaluateCompatibilityScore(
  seeker: SyntheticDiscoveryProfile,
  candidate: SyntheticDiscoveryProfile
): { scorePercent: number; sharedTags: string[]; distanceKm: number } {
  let score = 74
  if (candidate.faith.toLowerCase() === seeker.faith.toLowerCase()) {
    score += 12
  } else {
    score += 5
  }
  const seekerSet = new Set(seeker.lifestyleTags)
  const sharedTags = candidate.lifestyleTags.filter((t) => seekerSet.has(t))
  if (sharedTags.length > 0) {
    score += Math.min(9, sharedTags.length * 3)
  }
  const distanceKm = haversineKm(
    seeker.latitude,
    seeker.longitude,
    candidate.latitude,
    candidate.longitude
  )
  if (distanceKm <= 15) {
    score += 5
  }
  if (candidate.idVerified || candidate.phoneVerified) {
    score += 3
  }
  return {
    scorePercent: Math.min(98, Math.max(70, score)),
    sharedTags,
    distanceKm,
  }
}
