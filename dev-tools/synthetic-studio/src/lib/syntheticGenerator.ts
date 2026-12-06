import { GoogleGenAI } from '@google/genai'
import {
  DIETARY_OPTIONS,
  FITNESS_RHYTHMS,
  LIFESTYLE_TAGS_CORE,
  LIFESTYLE_TAGS_DIVERGENT,
  MaritalStatus,
  ORYN_FAITH_TAXONOMY,
  OrynGender,
  PRACTICE_CADENCES,
  PROMPT_QUESTIONS,
  REFLECTION_HABITS,
  SECONDARY_PROMPT_QUESTIONS,
  SyntheticDiscoveryProfile,
  SyntheticScenarioId,
  expectedPreferredGenders,
} from './orynSchema'

export interface GenerateBatchConfig {
  seedBatchId: string
  maleCount: number
  femaleCount: number
  minAge: number
  maxAge: number
  mode: 'gemini_with_fallback' | 'deterministic'
}

export interface GeneratedBatchResult {
  profiles: SyntheticDiscoveryProfile[]
  resolvedProvider: 'gemini' | 'deterministic_fallback' | 'deterministic_only'
  generationNotes: string
}

const MALE_FIRST_NAMES = [
  'Kieran', 'Rami', 'Soren', 'Idris', 'Callum', 'Zayd', 'Mateo', 'Nabil', 'Tarek', 'Alistair',
  'Faris', 'Declan', 'Yusuf', 'Rowan', 'Karim', 'Hamza', 'Lukas', 'Samir', 'Ewan', 'Adnan',
  'Bram', 'Kamil', 'Malik', 'Owen', 'Haris', 'Julian', 'Faisal', 'Rafael', 'Noah', 'Imran',
  'Darius', 'Caleb', 'Bilal', 'Henrik', 'Salman', 'Jonas', 'Toby', 'Zaki', 'Gideon', 'Rashid',
  'Victor', 'Hasan', 'Arthur', 'Waleed', 'Theo', 'Nadir', 'Felix', 'Mazin', 'Sami', 'Ansel',
]

const FEMALE_FIRST_NAMES = [
  'Nadia', 'Linnea', 'Layla', 'Clara', 'Amina', 'Freya', 'Hana', 'Miriam', 'Zara', 'Maren',
  'Samira', 'Tessa', 'Leila', 'Astrid', 'Rania', 'Sienna', 'Yara', 'Beatrice', 'Dina', 'Fiona',
  'Salma', 'Camille', 'Farah', 'Naomi', 'Khadija', 'Iris', 'Ayla', 'Helena', 'Yasmin', 'Eleanor',
  'Noor', 'Ananya', 'Safa', 'Juliet', 'Mariam', 'Daphne', 'Laila', 'Phoebe', 'Noura', 'Mei',
  'Hiba', 'Margot', 'Sana', 'Sylvie', 'Aaliyah', 'Mina', 'Zainab', 'Sabine', 'Imani', 'Chloe',
]

const MIDDLE_INITIALS = [
  'A.', 'B.', 'C.', 'D.', 'E.', 'F.', 'G.', 'H.', 'J.', 'K.', 'L.', 'M.', 'N.', 'R.', 'S.', 'T.',
]

interface CityHub {
  cityName: string
  neighborhoods: string[]
  latitude: number
  longitude: number
  iso3: string
  heritage: string
  languages: string[]
}

const CITY_HUBS: CityHub[] = [
  {
    cityName: 'London',
    neighborhoods: ['Marylebone', 'Bloomsbury', 'Kensington', 'Hampstead', 'Greenwich', 'Clerkenwell'],
    latitude: 51.5203,
    longitude: -0.1554,
    iso3: 'GBR',
    heritage: 'British & Mediterranean',
    languages: ['English', 'Arabic'],
  },
  {
    cityName: 'Toronto',
    neighborhoods: ['Yorkville', 'Annex', 'Riverdale', 'Rosedale'],
    latitude: 43.6709,
    longitude: -79.3933,
    iso3: 'CAN',
    heritage: 'South Asian & Canadian',
    languages: ['English', 'French', 'Urdu'],
  },
  {
    cityName: 'New York',
    neighborhoods: ['SoHo', 'Brooklyn Heights', 'Upper West Side', 'Gramercy'],
    latitude: 40.7233,
    longitude: -74.003,
    iso3: 'USA',
    heritage: 'Levantine & American',
    languages: ['English', 'Spanish'],
  },
  {
    cityName: 'Dubai',
    neighborhoods: ['DIFC', 'Jumeirah', 'Alserkal', 'Downtown'],
    latitude: 25.2116,
    longitude: 55.2816,
    iso3: 'ARE',
    heritage: 'Gulf & North African',
    languages: ['Arabic', 'English'],
  },
  {
    cityName: 'Istanbul',
    neighborhoods: ['Nisantasi', 'Kadikoy', 'Cihangir', 'Bebek'],
    latitude: 41.0522,
    longitude: 28.9939,
    iso3: 'TUR',
    heritage: 'Anatolian & European',
    languages: ['Turkish', 'English'],
  },
  {
    cityName: 'Oxford',
    neighborhoods: ['Jericho', 'Summertown', 'Grandpont'],
    latitude: 51.752,
    longitude: -1.2577,
    iso3: 'GBR',
    heritage: 'British South Asian',
    languages: ['English', 'Hindi'],
  },
]

const OCCUPATIONS = [
  ['Architectural Designer', 'Civic Form Studio', "Master's in Architecture", 'UCL Bartlett'],
  ['Urban Mobility Planner', 'Public Realm Lab', 'MSc Urbanism', 'LSE'],
  ['Clinical Psychologist', 'Harbour Practice', 'DClinPsy', "King's College"],
  ['Botanical Conservator', 'Glasshouse Trust', 'MSc Conservation', 'Edinburgh'],
  ['Acoustic Engineer', 'Resonance Atelier', 'MEng Acoustics', 'McGill'],
  ['Documentary Editor', 'Northlight Films', 'BA Anthropology', 'SOAS'],
  ['Pediatric Cardiologist', 'St Jude Clinic', 'MD Medicine', 'Oxford'],
  ['Civic Data Researcher', 'Alder Institute', 'PhD Applied Math', 'Imperial'],
  ['Museum Archivist', 'Albion Heritage', 'MA Curatorial Studies', 'Courtauld'],
  ['Sustainable Agronomist', 'Meadow Cooperative', 'MSc Ecology', 'Cornell'],
  ['Ceramicist & Educator', 'Kiln House Collective', 'BFA Fine Craft', 'Central Saint Martins'],
  ['Renewable Grid Architect', 'Helios Commons', 'MEng Electrical', 'Waterloo'],
]

function createRng(seedStr: string) {
  let h = 2166136261 >>> 0
  for (let i = 0; i < seedStr.length; i++) {
    h ^= seedStr.charCodeAt(i)
    h = Math.imul(h, 16777619) >>> 0
  }
  return () => {
    h += 0x6d2b79f5
    let t = Math.imul(h ^ (h >>> 15), 1 | h)
    t ^= t + Math.imul(t ^ (t >>> 7), 61 | t)
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296
  }
}

function pickUniqueName(
  gender: OrynGender,
  index: number,
  usedNames: Set<string>,
  batchSlug: string
): string {
  const pool = gender === 'Man' ? MALE_FIRST_NAMES : FEMALE_FIRST_NAMES
  const base = pool[index % pool.length]
  if (!usedNames.has(base.toLowerCase())) {
    usedNames.add(base.toLowerCase())
    return base
  }
  const initial = MIDDLE_INITIALS[Math.floor(index / pool.length) % MIDDLE_INITIALS.length]
  let candidate = `${base} ${initial}`
  let suffix = 2
  while (usedNames.has(candidate.toLowerCase())) {
    candidate = `${base} ${initial} (${batchSlug.slice(0, 3).toUpperCase()}${suffix})`
    suffix++
  }
  usedNames.add(candidate.toLowerCase())
  return candidate
}

function dobIsoFromAge(age: number): string {
  const year = 2026 - age
  const month = String(((age * 7) % 12) + 1).padStart(2, '0')
  const day = String(((age * 11) % 27) + 1).padStart(2, '0')
  return `${year}-${month}-${day}`
}

function sanitizeBatchSlug(raw: string): string {
  const clean = raw.trim().replace(/[^a-zA-Z0-9_-]/g, '_').slice(0, 48)
  return clean.length >= 3 ? clean : 'oryn_batch_01'
}

function assignScenarioForIndex(
  gender: OrynGender,
  idx: number,
  totalForGender: number
): SyntheticScenarioId {
  // Guarantee every single scenario cohort exists for automated testing
  if (idx === 0 || idx === 1) return 'high_compatibility'
  if (idx === 2 || idx === 3) return 'moderate_compatibility'
  if (idx === 4 || idx === 5) return 'low_compatibility'
  if (idx === 6 || idx === 7) return 'incompatible_age'
  if (idx === 8 || idx === 9) return 'incompatible_relationship_goals'
  if (idx === 10 || idx === 11) return 'divergent_interests'
  if (idx === 12 || idx === 13) return 'divergent_lifestyle'
  if (idx === 14 && gender === 'Woman') return 'no_eligible_candidates'
  if (idx === 14 && gender === 'Man') return 'divergent_lifestyle'
  if (idx === 15 && totalForGender > 15) return 'asymmetric_mutual_preferences'
  return 'general_pool'
}

function buildDeterministicProfile(
  gender: OrynGender,
  idx: number,
  totalForGender: number,
  config: GenerateBatchConfig,
  usedNames: Set<string>,
  rand: () => number
): SyntheticDiscoveryProfile {
  const batchSlug = sanitizeBatchSlug(config.seedBatchId)
  const scenario = assignScenarioForIndex(gender, idx, totalForGender)
  const sexTag = gender === 'Man' ? 'man' : 'woman'
  const userId = `syn_${batchSlug}_${sexTag}_${String(idx + 1).padStart(3, '0')}`
  const displayName = pickUniqueName(gender, idx, usedNames, batchSlug)

  const minBound = Math.max(18, Math.min(77, config.minAge))
  const maxBound = Math.max(minBound, Math.min(77, config.maxAge))

  let age = minBound + Math.floor(rand() * (maxBound - minBound + 1))
  let maritalStatus: MaritalStatus = idx % 7 === 0 ? 'Previously Partnered' : idx % 13 === 0 ? 'Widowed' : 'Single'

  const faithKeys = Object.keys(ORYN_FAITH_TAXONOMY)
  let faith = faithKeys[(idx + (gender === 'Man' ? 0 : 2)) % faithKeys.length]
  let branchNames = Object.keys(ORYN_FAITH_TAXONOMY[faith].branches)
  let faithBranch = branchNames[idx % branchNames.length]
  let schoolOptions = ORYN_FAITH_TAXONOMY[faith].branches[faithBranch]
  let schoolOfThought = schoolOptions[idx % schoolOptions.length]

  let hub = CITY_HUBS[idx % CITY_HUBS.length]
  let neighborhood = hub.neighborhoods[idx % hub.neighborhoods.length]
  let latitude = Number((hub.latitude + (rand() - 0.5) * 0.04).toFixed(4))
  let longitude = Number((hub.longitude + (rand() - 0.5) * 0.04).toFixed(4))
  let practiceLevel: string = PRACTICE_CADENCES[idx % PRACTICE_CADENCES.length]
  let dietaryLiving: string = DIETARY_OPTIONS[idx % DIETARY_OPTIONS.length]
  let reflectionHabit: string = REFLECTION_HABITS[idx % REFLECTION_HABITS.length]
  let fitnessRhythm: string = FITNESS_RHYTHMS[idx % FITNESS_RHYTHMS.length]
  let lifestyleTags: string[] = [
    LIFESTYLE_TAGS_CORE[idx % LIFESTYLE_TAGS_CORE.length],
    LIFESTYLE_TAGS_CORE[(idx + 3) % LIFESTYLE_TAGS_CORE.length],
    LIFESTYLE_TAGS_CORE[(idx + 6) % LIFESTYLE_TAGS_CORE.length],
  ]
  let preferredAgeMin = Math.max(18, age - 5)
  let preferredAgeMax = Math.min(77, age + 7)
  let preferredMaxDistanceKm = 50

  // Scenario-specific deterministic shaping for exact testability
  if (scenario === 'high_compatibility') {
    age = gender === 'Man' ? 30 : 28
    maritalStatus = 'Single'
    faith = 'Muslim'
    faithBranch = 'Sunni'
    schoolOfThought = 'Hanafi'
    practiceLevel = 'Practicing Regularly'
    dietaryLiving = 'Halal / Conscious Dining'
    hub = CITY_HUBS[0]
    neighborhood = 'Marylebone'
    latitude = 51.5214
    longitude = -0.1512
    lifestyleTags = ['Architecture', 'Quiet Mornings', 'Tea Rituals', 'Bookshops']
    preferredAgeMin = 25
    preferredAgeMax = 38
    preferredMaxDistanceKm = 50
  } else if (scenario === 'moderate_compatibility') {
    age = 33
    maritalStatus = 'Single'
    faith = 'Spiritual'
    faithBranch = 'Interfaith Roots'
    schoolOfThought = 'Universal Reflection'
    hub = CITY_HUBS[0]
    neighborhood = 'Greenwich'
    latitude = 51.4826
    longitude = -0.0077
    lifestyleTags = ['Architecture', 'Travel', 'Culinary Arts']
  } else if (scenario === 'low_compatibility') {
    age = 36
    faith = 'Atheist'
    faithBranch = 'Scientific Naturalism'
    schoolOfThought = 'Philosophical Inquiry'
    practiceLevel = 'Philosophical & Values-Focused'
    hub = CITY_HUBS[3] // Dubai (~5500 km from London)
    neighborhood = 'DIFC'
    latitude = 25.2116
    longitude = 55.2816
    lifestyleTags = [...LIFESTYLE_TAGS_DIVERGENT.slice(0, 3)]
  } else if (scenario === 'incompatible_age') {
    age = idx % 2 === 0 ? Math.max(18, minBound) : Math.min(77, maxBound >= 64 ? 66 : maxBound)
    if (age >= 25 && age <= 38) age = 19 // Guarantee outside standard 25..38 window
    hub = CITY_HUBS[0]
    neighborhood = 'Bloomsbury'
    latitude = 51.523
    longitude = -0.129
  } else if (scenario === 'incompatible_relationship_goals') {
    age = 41
    maritalStatus = idx % 2 === 0 ? 'Widowed' : 'Previously Partnered'
    hub = CITY_HUBS[0]
    neighborhood = 'Hampstead'
    latitude = 51.556
    longitude = -0.178
  } else if (scenario === 'divergent_interests') {
    lifestyleTags = [
      LIFESTYLE_TAGS_DIVERGENT[idx % LIFESTYLE_TAGS_DIVERGENT.length],
      LIFESTYLE_TAGS_DIVERGENT[(idx + 1) % LIFESTYLE_TAGS_DIVERGENT.length],
      LIFESTYLE_TAGS_DIVERGENT[(idx + 2) % LIFESTYLE_TAGS_DIVERGENT.length],
    ]
  } else if (scenario === 'divergent_lifestyle') {
    dietaryLiving = 'No Specific Restriction'
    practiceLevel = 'Quiet & Personal'
    fitnessRhythm = 'Mindful Mobility'
  } else if (scenario === 'no_eligible_candidates') {
    age = 74
    hub = {
      cityName: 'Reykjavik',
      neighborhoods: ['101 Harbour'],
      latitude: 64.1466,
      longitude: -21.9426,
      iso3: 'ISL',
      heritage: 'Nordic & Maritime',
      languages: ['Icelandic', 'English'],
    }
    neighborhood = '101 Harbour'
    latitude = 64.1466
    longitude = -21.9426
    preferredAgeMin = 72
    preferredAgeMax = 77
    preferredMaxDistanceKm = 10
  } else if (scenario === 'asymmetric_mutual_preferences') {
    hub = CITY_HUBS[0]
    neighborhood = 'Marylebone'
    latitude = 51.5208
    longitude = -0.1548
    if (gender === 'Woman') {
      age = 42
      preferredAgeMin = 28
      preferredAgeMax = 45
      preferredMaxDistanceKm = 50
    } else {
      age = 31
      preferredAgeMin = 24
      preferredAgeMax = 33
      preferredMaxDistanceKm = 50
    }
  }

  const occ = OCCUPATIONS[(idx + (gender === 'Man' ? 1 : 0)) % OCCUPATIONS.length]
  const heightCm =
    gender === 'Man'
      ? 173 + (idx % 16)
      : 158 + (idx % 15)

  const promptQuestion = PROMPT_QUESTIONS[idx % PROMPT_QUESTIONS.length]
  const secondaryPromptQuestion =
    SECONDARY_PROMPT_QUESTIONS[idx % SECONDARY_PROMPT_QUESTIONS.length]

  const bio = `${occ[0]} based in ${neighborhood}, ${hub.cityName}. Shaped by ${faith} reflections, unhurried tea, ${lifestyleTags[0].toLowerCase()}, and sincere dialogue rooted in kindness.`
  const promptAnswer = `Building a calm rhythm around ${lifestyleTags.slice(0, 2).join(' and ').toLowerCase()}, thoughtful presence, and mutual respect.`
  const secondaryPromptAnswer = `Slow mornings in ${neighborhood} with a notebook, ${dietaryLiving.toLowerCase()} meals, and long walks.`

  return {
    userId,
    displayName,
    age,
    dateOfBirthIso: dobIsoFromAge(age),
    gender,
    interestedIn: expectedPreferredGenders(gender),
    maritalStatus,
    bio: bio.slice(0, 480),
    faith,
    faithBranch,
    schoolOfThought,
    practiceLevel,
    dietaryLiving,
    reflectionHabit,
    customFaithWriteIn: '',
    heightCm,
    fitnessRhythm,
    heritage: hub.heritage,
    primaryNationality: hub.iso3,
    dualNationality: '',
    hometown: `${neighborhood}, ${hub.cityName}`,
    occupation: occ[0],
    companyOrStudio: occ[1],
    education: occ[2],
    almaMater: occ[3],
    cityName: hub.cityName,
    neighborhoodName: neighborhood,
    latitude,
    longitude,
    lifestyleTags,
    promptQuestion,
    promptAnswer,
    secondaryPromptQuestion,
    secondaryPromptAnswer,
    voiceIntroLabel: `Quiet reflections from ${neighborhood}`,
    voiceIntroSeconds: 20 + (idx % 18),
    photoUrl: '',
    phoneVerified: false,
    photoVerified: false,
    idVerified: false,
    discoverable: true,
    compatibilityHighlights: [
      `${faith} • ${faithBranch}`,
      `${neighborhood} • ${hub.cityName}`,
      `Synthetic • ${scenario}`,
    ],
    languages: hub.languages,
    isSynthetic: true,
    seedBatchId: batchSlug,
    syntheticScenario: scenario,
    preferredAgeMin,
    preferredAgeMax,
    preferredMaxDistanceKm,
    createdAtIso: new Date().toISOString(),
  }
}

async function enrichProfilesWithGemini(
  profiles: SyntheticDiscoveryProfile[],
  apiKey: string
): Promise<{ profiles: SyntheticDiscoveryProfile[]; enrichedCount: number }> {
  const ai = new GoogleGenAI({ apiKey })
  const chunkSize = 20
  const updated = [...profiles]
  let enrichedCount = 0

  for (let start = 0; start < updated.length; start += chunkSize) {
    const slice = updated.slice(start, start + chunkSize)
    const inputSummary = slice.map((p) => ({
      userId: p.userId,
      displayName: p.displayName,
      age: p.age,
      gender: p.gender,
      city: `${p.neighborhoodName}, ${p.cityName}`,
      occupation: p.occupation,
      faith: `${p.faith} (${p.faithBranch})`,
      maritalStatus: p.maritalStatus,
      tags: p.lifestyleTags,
      scenario: p.syntheticScenario,
    }))

    const prompt = [
      'Generate natural, warm, completely fictional dating profile copy for ORYN.',
      'Rules: Do NOT mention real celebrities, do NOT include email/phone/URLs/handles, avoid the words marriage/nikah/engagement/matrimonial, keep bio 120-280 chars and promptAnswer 80-200 chars.',
      'Return strictly a JSON array of objects with keys: userId, bio, promptAnswer, secondaryPromptAnswer.',
      JSON.stringify(inputSummary),
    ].join('\n\n')

    const response = await ai.models.generateContent({
      model: 'gemini-2.5-flash',
      contents: prompt,
      config: { responseMimeType: 'application/json' },
    })

    const rawText = response.text ?? ''
    const parsed = JSON.parse(rawText) as Array<{
      userId: string
      bio?: string
      promptAnswer?: string
      secondaryPromptAnswer?: string
    }>
    const byId = new Map(parsed.map((item) => [item.userId, item]))
    for (let i = 0; i < slice.length; i++) {
      const target = slice[i]
      const item = byId.get(target.userId)
      if (!item) continue
      const safeBio = item.bio?.replace(/(marriage|married|nikah|engagement|engaged|matrimonial)/gi, 'partnership').trim()
      const safeAns = item.promptAnswer?.replace(/(marriage|married|nikah|engagement|engaged|matrimonial)/gi, 'partnership').trim()
      const safeSec = item.secondaryPromptAnswer?.replace(/(marriage|married|nikah|engagement|engaged|matrimonial)/gi, 'partnership').trim()
      if (safeBio && safeBio.length >= 25 && safeBio.length <= 450) {
        updated[start + i] = {
          ...target,
          bio: safeBio,
          promptAnswer: safeAns && safeAns.length <= 360 ? safeAns : target.promptAnswer,
          secondaryPromptAnswer: safeSec && safeSec.length <= 360 ? safeSec : target.secondaryPromptAnswer,
        }
        enrichedCount++
      }
    }
  }

  return { profiles: updated, enrichedCount }
}

export async function generateSyntheticProfiles(
  config: GenerateBatchConfig
): Promise<GeneratedBatchResult> {
  const usedNames = new Set<string>()
  const rand = createRng(config.seedBatchId)
  const males: SyntheticDiscoveryProfile[] = []
  const females: SyntheticDiscoveryProfile[] = []

  for (let i = 0; i < config.maleCount; i++) {
    males.push(
      buildDeterministicProfile('Man', i, config.maleCount, config, usedNames, rand)
    )
  }
  for (let i = 0; i < config.femaleCount; i++) {
    females.push(
      buildDeterministicProfile('Woman', i, config.femaleCount, config, usedNames, rand)
    )
  }

  // Interleave men & women so paginated tables showcase balanced cohorts right away
  const combined: SyntheticDiscoveryProfile[] = []
  const maxLen = Math.max(males.length, females.length)
  for (let i = 0; i < maxLen; i++) {
    if (i < females.length) combined.push(females[i])
    if (i < males.length) combined.push(males[i])
  }

  if (config.mode === 'gemini_with_fallback') {
    const apiKey = process.env.GEMINI_API_KEY?.trim()
    if (apiKey) {
      try {
        const { profiles, enrichedCount } = await enrichProfilesWithGemini(combined, apiKey)
        return {
          profiles,
          resolvedProvider: 'gemini',
          generationNotes: `Generated ${combined.length} synthetic profiles with Gemini 2.5 Flash (${enrichedCount} enriched).`,
        }
      } catch (err) {
        const reason = err instanceof Error ? err.message : 'Unknown Gemini error'
        return {
          profiles: combined,
          resolvedProvider: 'deterministic_fallback',
          generationNotes: `Gemini unavailable (${reason}); cleanly completed with deterministic procedural templates.`,
        }
      }
    }
    return {
      profiles: combined,
      resolvedProvider: 'deterministic_fallback',
      generationNotes:
        'GEMINI_API_KEY not configured on server; generated via deterministic procedural fallback.',
    }
  }

  return {
    profiles: combined,
    resolvedProvider: 'deterministic_only',
    generationNotes: `Generated ${combined.length} profiles deterministically.`,
  }
}
