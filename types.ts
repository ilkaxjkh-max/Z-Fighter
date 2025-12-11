export type AppName = 'home' | 'train' | 'story' | 'sideStory' | 'status' | 'menu' | 'character' | 'shop' | 'battle' | 'abilities' | 'inventory' | 'forms' | 'system';

export type RaceType = 'Saiyan' | 'Human' | 'Namekian' | 'Frieza Race' | 'Majin';

export interface Race {
  name: RaceType;
  hpMod: number;
  strMod: number;
  agiMod: number;
  kiMod: number;
}

export interface Clan {
  name: string;
  hp: number;
  str: number;
  agi: number;
  ki: number;
}

export interface Trait {
  name: string;
  description: string;
  effect: { stat: 'hp' | 'str' | 'agi' | 'ki' | 'xp', multiplier: number };
}

export interface Form {
  id: string;
  name: string;
  description: string;
  multiplier: number; // Applies to Str/Ki/Agi
  drain: number; // HP or Ki drain per turn
  drainType: 'hp' | 'ki';
  levelReq: number;
  raceReq?: RaceType;
}

export type ItemType = 'Sword' | 'Equipment' | 'Food' | 'XP Boost';

export interface Item {
  id: string;
  name: string;
  type: ItemType;
  cost: number;
  description: string;
  statBoost?: { stat: 'hp' | 'str' | 'agi' | 'ki' | 'xp', amount: number, isPermanent?: boolean };
}

export type SkillType = 'Ki' | 'Strength';

export interface Skill {
  id: string;
  name: string;
  type: SkillType;
  levelReq: number;
  kiCost: number;
  damageMultiplier: number;
  description: string;
  isBuff?: boolean;
}

export interface Enemy {
  id: string;
  name: string;
  hp: number;
  maxHp: number;
  ki: number;
  maxKi: number;
  str: number;
  xpReward: number;
}

export interface PlayerState {
  isCreated: boolean;
  name: string;
  race: Race;
  clan: Clan;
  trait: Trait;
  
  // Base stats (before equipment/forms)
  hp: number; maxHp: number;
  ki: number; maxKi: number;
  str: number;
  agi: number;
  
  // Progression
  level: number;
  xp: number;
  maxXp: number;
  statPoints: number;
  gold: number;
  storyProgress: number;

  // Inventory & Equipment
  inventory: Item[];
  equippedWeapon: Item | null;
  equippedArmor: Item | null;

  // Skills & Forms
  unlockedKiSkills: string[];
  unlockedStrSkills: string[];
  equippedKiSkills: Skill[];
  equippedStrSkills: Skill[];
  unlockedForms: string[];
  activeForm: Form | null;
}