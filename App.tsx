import React, { useState, useEffect } from 'react';
import { 
  Sword, Zap, Menu as MenuIcon, User, 
  ShoppingCart, Dumbbell, BookOpen, MessageCircle, 
  ArrowLeft, Battery, Wifi, Signal, Play, Activity,
  Dna, Star, Flame, Lock, Shield, Backpack, UserCircle, PlusCircle, Map, Settings, Save
} from 'lucide-react';
import { GoogleGenAI } from "@google/genai";
import { CLANS, KI_SKILLS, STR_SKILLS, SHOP_ITEMS, STORY_ENEMIES, RACES, TRAITS, FORMS, SIDE_MISSIONS } from './constants';
import { PlayerState, AppName, Item, Skill, Enemy, Clan, Race, Trait, Form } from './types';

// --- INITIAL STATE ---
const INITIAL_PLAYER: PlayerState = {
  isCreated: false,
  name: "Fighter",
  race: RACES[1], // Human default
  hp: 100, maxHp: 100,
  ki: 50, maxKi: 50,
  str: 10, agi: 10,
  level: 1, xp: 0, maxXp: 100,
  statPoints: 0,
  gold: 500,
  clan: CLANS[0],
  trait: TRAITS[0],
  inventory: [],
  equippedWeapon: null,
  equippedArmor: null,
  unlockedKiSkills: ["k1"],
  unlockedStrSkills: ["s0"],
  equippedKiSkills: [],
  equippedStrSkills: [],
  unlockedForms: [],
  activeForm: null,
  storyProgress: 0,
};

export default function App() {
  // Initialize state from LocalStorage if available
  const [player, setPlayer] = useState<PlayerState>(() => {
    try {
      const saved = localStorage.getItem('z_fighter_save_v1');
      if (saved) {
        return { ...INITIAL_PLAYER, ...JSON.parse(saved) };
      }
    } catch (e) {
      console.error("Failed to load save", e);
    }
    return INITIAL_PLAYER;
  });

  const [currentApp, setCurrentApp] = useState<AppName>('home');
  const [battleEnemy, setBattleEnemy] = useState<Enemy | null>(null);
  const [battleContext, setBattleContext] = useState<'story' | 'side'>('story'); 

  // Auto-Save whenever player state changes
  useEffect(() => {
    localStorage.setItem('z_fighter_save_v1', JSON.stringify(player));
  }, [player]);
  
  // Initialize Skills on Start (only if new game)
  useEffect(() => {
    if (!player.isCreated) {
        const initialKi = KI_SKILLS.filter(s => s.id === "k1");
        const initialStr = STR_SKILLS.filter(s => s.id === "s0");
        setPlayer(p => ({
            ...p,
            equippedKiSkills: initialKi,
            equippedStrSkills: initialStr
        }));
    }
  }, [player.isCreated]);

  const getEffectiveStats = () => {
    let str = player.str;
    let agi = player.agi;
    let maxHp = player.maxHp;
    let maxKi = player.maxKi;

    // Apply Equipment
    if (player.equippedWeapon?.statBoost) {
      if (player.equippedWeapon.statBoost.stat === 'str') str += player.equippedWeapon.statBoost.amount;
      if (player.equippedWeapon.statBoost.stat === 'agi') agi += player.equippedWeapon.statBoost.amount;
      if (player.equippedWeapon.statBoost.stat === 'hp') maxHp += player.equippedWeapon.statBoost.amount;
      if (player.equippedWeapon.statBoost.stat === 'ki') maxKi += player.equippedWeapon.statBoost.amount;
    }
    if (player.equippedArmor?.statBoost) {
      if (player.equippedArmor.statBoost.stat === 'str') str += player.equippedArmor.statBoost.amount;
      if (player.equippedArmor.statBoost.stat === 'agi') agi += player.equippedArmor.statBoost.amount;
      if (player.equippedArmor.statBoost.stat === 'hp') maxHp += player.equippedArmor.statBoost.amount;
      if (player.equippedArmor.statBoost.stat === 'ki') maxKi += player.equippedArmor.statBoost.amount;
    }

    // Apply Form Multiplier
    if (player.activeForm) {
      str = Math.floor(str * player.activeForm.multiplier);
      agi = Math.floor(agi * player.activeForm.multiplier);
      maxKi = Math.floor(maxKi * player.activeForm.multiplier);
    }
    
    // Apply Trait Multiplier
    if(player.trait.effect.stat === 'str') str = Math.floor(str * player.trait.effect.multiplier);
    if(player.trait.effect.stat === 'agi') agi = Math.floor(agi * player.trait.effect.multiplier);
    if(player.trait.effect.stat === 'hp') maxHp = Math.floor(maxHp * player.trait.effect.multiplier);
    if(player.trait.effect.stat === 'ki') maxKi = Math.floor(maxKi * player.trait.effect.multiplier);

    return { str, agi, maxHp, maxKi };
  };

  const calculateBP = () => {
    const s = getEffectiveStats();
    return Math.floor((s.str + s.agi + s.maxKi + s.maxHp) * player.level);
  };

  const gainXp = (amount: number) => {
    setPlayer(prev => {
      let newXp = prev.xp + amount;
      let newLevel = prev.level;
      let newMaxXp = prev.maxXp;
      let newStatPoints = prev.statPoints;
      
      // Level Up Logic
      if (newXp >= newMaxXp) {
        newLevel += 1;
        newXp = newXp - newMaxXp;
        newMaxXp = Math.floor(newMaxXp * 1.5);
        newStatPoints += 5; // Grant points
      }

      return {
        ...prev,
        level: newLevel,
        xp: newXp,
        maxXp: newMaxXp,
        statPoints: newStatPoints,
        // Heal on level up
        hp: prev.maxHp,
        ki: prev.maxKi
      };
    });
  };

  const startBattle = (enemy: Enemy, context: 'story' | 'side' = 'story') => {
    setBattleEnemy({ ...enemy }); 
    setBattleContext(context);
    setCurrentApp('battle');
  };

  const goHome = () => setCurrentApp('home');

  return (
    <div className="relative w-[360px] h-[720px] bg-black rounded-[40px] border-8 border-gray-800 shadow-2xl overflow-hidden ring-4 ring-gray-900/50 font-sans">
      {/* Phone Status Bar */}
      <div className="absolute top-0 w-full h-8 bg-black z-50 flex justify-between items-center px-6 text-white text-xs">
        <span>12:00</span>
        <div className="flex gap-2">
          <Signal size={12} />
          <Wifi size={12} />
          <Battery size={12} />
        </div>
      </div>

      {/* Dynamic Island / Notch */}
      <div className="absolute top-2 left-1/2 -translate-x-1/2 w-24 h-6 bg-black rounded-full z-50"></div>

      {/* Main Content Area */}
      <div className="w-full h-full pt-10 pb-8 bg-slate-900 text-white overflow-y-auto relative scrollbar-hide">
        {!player.isCreated ? (
          <CharacterCreationScreen 
            onComplete={(name, race, clan, trait) => {
              setPlayer(prev => ({
                ...prev,
                isCreated: true,
                name,
                race,
                clan,
                trait,
                // Initial boosts from lineage
                str: prev.str + race.strMod * 5 + clan.str,
                agi: prev.agi + race.agiMod * 5 + clan.agi,
                maxHp: prev.maxHp + race.hpMod * 20 + clan.hp,
                hp: prev.maxHp + race.hpMod * 20 + clan.hp,
                maxKi: prev.maxKi + race.kiMod * 10 + clan.ki,
                ki: prev.maxKi + race.kiMod * 10 + clan.ki,
              }));
            }} 
          />
        ) : (
          <>
            {currentApp === 'home' && (
              <HomeScreen 
                setApp={setCurrentApp} 
                player={player} 
                bp={calculateBP()} 
              />
            )}
            {currentApp === 'status' && <StatusApp player={player} setPlayer={setPlayer} bp={calculateBP()} back={goHome} />}
            {currentApp === 'menu' && <MenuApp player={player} bp={calculateBP()} back={goHome} />}
            {currentApp === 'train' && <TrainApp player={player} setPlayer={setPlayer} gainXp={gainXp} back={goHome} />}
            {currentApp === 'story' && <StoryApp player={player} startBattle={startBattle} back={goHome} />}
            {currentApp === 'sideStory' && <SideStoryApp player={player} startBattle={startBattle} back={goHome} />}
            {currentApp === 'shop' && <ShopApp player={player} setPlayer={setPlayer} back={goHome} />}
            {currentApp === 'abilities' && <AbilitiesApp player={player} setPlayer={setPlayer} back={goHome} />}
            {currentApp === 'inventory' && <InventoryApp player={player} setPlayer={setPlayer} back={goHome} />}
            {currentApp === 'forms' && <FormsApp player={player} setPlayer={setPlayer} back={goHome} />}
            {currentApp === 'character' && <CharacterApp back={goHome} />}
            {currentApp === 'system' && <SystemApp player={player} setPlayer={setPlayer} back={goHome} />}
            {currentApp === 'battle' && battleEnemy && (
              <BattleApp 
                player={player} 
                enemy={battleEnemy} 
                setPlayer={setPlayer} 
                gainXp={gainXp}
                onRun={() => setCurrentApp(battleContext === 'story' ? 'story' : 'sideStory')}
                effectiveStats={getEffectiveStats()}
                onWin={() => {
                    setPlayer(p => {
                      const rewards = {
                        ...p,
                        gold: p.gold + (battleEnemy.xpReward * 2)
                      };
                      if (battleContext === 'story') {
                        rewards.storyProgress = p.storyProgress + 1;
                      }
                      return rewards;
                    });
                    setCurrentApp(battleContext === 'story' ? 'story' : 'sideStory');
                }}
              />
            )}
          </>
        )}
      </div>

      {/* Home Indicator */}
      <div className="absolute bottom-1 left-1/2 -translate-x-1/2 w-32 h-1 bg-white rounded-full opacity-50"></div>
    </div>
  );
}

// --- COMPONENTS ---

const CharacterCreationScreen = ({ onComplete }: { onComplete: (n: string, r: Race, c: Clan, t: Trait) => void }) => {
  const [name, setName] = useState('');
  const [selectedRace, setSelectedRace] = useState<Race>(RACES[1]);
  const [rolledClan, setRolledClan] = useState<Clan | null>(null);
  const [rolledTrait, setRolledTrait] = useState<Trait | null>(null);
  const [isSpinningClan, setIsSpinningClan] = useState(false);
  const [isSpinningTrait, setIsSpinningTrait] = useState(false);

  const spinClan = () => {
    setIsSpinningClan(true);
    let count = 0;
    const interval = setInterval(() => {
      setRolledClan(CLANS[Math.floor(Math.random() * CLANS.length)]);
      count++;
      if (count > 10) {
        clearInterval(interval);
        setIsSpinningClan(false);
      }
    }, 100);
  };

  const spinTrait = () => {
    setIsSpinningTrait(true);
    let count = 0;
    const interval = setInterval(() => {
      setRolledTrait(TRAITS[Math.floor(Math.random() * TRAITS.length)]);
      count++;
      if (count > 10) {
        clearInterval(interval);
        setIsSpinningTrait(false);
      }
    }, 100);
  };

  const handleStart = () => {
    if (name && rolledClan && rolledTrait) {
      onComplete(name, selectedRace, rolledClan, rolledTrait);
    }
  };

  return (
    <div className="p-6 h-full flex flex-col items-center justify-center bg-gray-900 space-y-6">
      <h1 className="text-3xl font-scouter text-yellow-400 mb-4">Registry</h1>
      
      <div className="w-full">
        <label className="text-xs text-blue-300 uppercase font-bold">Name</label>
        <input 
          type="text" 
          value={name} 
          onChange={(e) => setName(e.target.value)}
          className="w-full bg-gray-800 border-b-2 border-blue-500 p-2 text-white focus:outline-none mb-4"
          placeholder="Enter name..."
        />
      </div>

      <div className="w-full">
        <label className="text-xs text-blue-300 uppercase font-bold">Race</label>
        <div className="grid grid-cols-2 gap-2 mt-2">
          {RACES.map(r => (
            <button 
              key={r.name}
              onClick={() => setSelectedRace(r)}
              className={`p-2 rounded text-xs font-bold border ${selectedRace.name === r.name ? 'bg-blue-600 border-blue-400' : 'bg-gray-800 border-gray-700'}`}
            >
              {r.name}
            </button>
          ))}
        </div>
      </div>

      <div className="w-full grid grid-cols-2 gap-4">
        <div>
          <label className="text-xs text-blue-300 uppercase font-bold block mb-2">Clan</label>
          <div className="bg-gray-800 p-2 rounded h-16 flex items-center justify-center text-center text-xs border border-gray-600">
            {rolledClan ? rolledClan.name : "???"}
          </div>
          <button 
            onClick={spinClan} 
            disabled={isSpinningClan}
            className="w-full mt-2 bg-purple-600 py-1 rounded text-xs font-bold disabled:opacity-50"
          >
            Spin Clan
          </button>
        </div>
        <div>
          <label className="text-xs text-blue-300 uppercase font-bold block mb-2">Trait</label>
           <div className="bg-gray-800 p-2 rounded h-16 flex items-center justify-center text-center text-xs border border-gray-600">
            {rolledTrait ? rolledTrait.name : "???"}
          </div>
          <button 
            onClick={spinTrait} 
            disabled={isSpinningTrait}
            className="w-full mt-2 bg-orange-600 py-1 rounded text-xs font-bold disabled:opacity-50"
          >
            Spin Trait
          </button>
        </div>
      </div>

      <button 
        onClick={handleStart}
        disabled={!name || !rolledClan || !rolledTrait}
        className="w-full bg-yellow-600 py-3 rounded-lg font-bold text-black mt-auto hover:bg-yellow-500 disabled:opacity-50 disabled:cursor-not-allowed"
      >
        START GAME
      </button>
    </div>
  );
};

const AppIcon = ({ icon: Icon, label, color, onClick }: any) => (
  <button onClick={onClick} className="flex flex-col items-center gap-2 transition-transform active:scale-95 group">
    <div className={`w-14 h-14 rounded-2xl ${color} flex items-center justify-center shadow-lg group-hover:brightness-110 border border-white/10`}>
      <Icon size={28} className="text-white" />
    </div>
    <span className="text-xs font-medium text-gray-200">{label}</span>
  </button>
);

const HomeScreen = ({ setApp, player, bp }: { setApp: (a: AppName) => void, player: PlayerState, bp: number }) => (
  <div className="p-6 h-full flex flex-col bg-slate-900 bg-[radial-gradient(ellipse_at_top,_var(--tw-gradient-stops))] from-slate-800 to-slate-900 overflow-y-auto">
    <div className="mb-6 mt-4">
      <div className="flex justify-between items-end">
        <div>
          <h1 className="text-3xl font-bold font-scouter text-transparent bg-clip-text bg-gradient-to-r from-yellow-400 to-orange-500">Z-OS</h1>
          <p className="text-sm text-gray-400">User: {player.name}</p>
        </div>
        <div className="text-right">
          <div className="text-[10px] text-blue-300 uppercase tracking-widest">Power Level</div>
          <span className="text-xl font-mono text-green-400 font-bold drop-shadow-lg">{bp.toLocaleString()}</span>
        </div>
      </div>
      <div className="mt-4 h-1 w-full bg-gray-800 rounded-full overflow-hidden">
        <div className="h-full bg-blue-500" style={{width: `${(player.xp/player.maxXp)*100}%`}}></div>
      </div>
      <div className="flex justify-between items-center mt-1">
          <span className="text-[10px] text-gray-500">Lvl {player.level}</span>
          {player.statPoints > 0 && <span className="text-[10px] text-yellow-400 animate-pulse font-bold">{player.statPoints} PTS Available</span>}
      </div>
    </div>
    
    <div className="grid grid-cols-4 gap-y-6 gap-x-2">
      <AppIcon icon={Activity} label="Status" color="bg-blue-600" onClick={() => setApp('status')} />
      <AppIcon icon={Backpack} label="Items" color="bg-teal-600" onClick={() => setApp('inventory')} />
      <AppIcon icon={Dumbbell} label="Train" color="bg-orange-600" onClick={() => setApp('train')} />
      <AppIcon icon={BookOpen} label="Story" color="bg-red-600" onClick={() => setApp('story')} />
      <AppIcon icon={Map} label="Side Story" color="bg-emerald-600" onClick={() => setApp('sideStory')} />
      <AppIcon icon={Flame} label="Abilities" color="bg-indigo-600" onClick={() => setApp('abilities')} />
      <AppIcon icon={Star} label="Forms" color="bg-yellow-600" onClick={() => setApp('forms')} />
      <AppIcon icon={ShoppingCart} label="Shop" color="bg-purple-600" onClick={() => setApp('shop')} />
      <AppIcon icon={MessageCircle} label="Z-Chat" color="bg-green-600" onClick={() => setApp('character')} />
      <AppIcon icon={Settings} label="System" color="bg-gray-600" onClick={() => setApp('system')} />
    </div>
  </div>
);

const BackButton = ({ onClick }: { onClick: () => void }) => (
  <button onClick={onClick} className="absolute top-4 left-4 p-2 bg-gray-800/80 backdrop-blur rounded-full hover:bg-gray-700 z-10 border border-gray-600">
    <ArrowLeft size={20} />
  </button>
);

// --- NEW SYSTEM APP ---
const SystemApp = ({ player, setPlayer, back }: { player: PlayerState, setPlayer: any, back: () => void }) => {
    
    const manualSave = () => {
        localStorage.setItem('z_fighter_save_v1', JSON.stringify(player));
        alert("Game Saved Successfully!");
    };

    const resetGame = () => {
        if(window.confirm("WARNING: This will delete all your progress. Are you sure?")) {
            setPlayer(INITIAL_PLAYER);
            localStorage.removeItem('z_fighter_save_v1');
            window.location.reload();
        }
    };

    return (
        <div className="p-6 min-h-full bg-gray-800 flex flex-col">
            <BackButton onClick={back} />
            <h2 className="text-2xl font-bold text-center mb-6 mt-2">System</h2>
            
            <div className="flex-1 space-y-4">
                <div className="bg-gray-900 p-4 rounded-xl border border-gray-700">
                    <h3 className="font-bold text-gray-400 mb-2">Save Data</h3>
                    <p className="text-xs text-gray-500 mb-4">Game saves automatically. You can force save here.</p>
                    <button onClick={manualSave} className="w-full bg-blue-600 py-3 rounded-lg font-bold flex items-center justify-center gap-2 hover:bg-blue-500">
                        <Save size={18} /> Force Save
                    </button>
                </div>

                 <div className="bg-red-900/20 p-4 rounded-xl border border-red-900/50 mt-auto">
                    <h3 className="font-bold text-red-400 mb-2">Danger Zone</h3>
                    <p className="text-xs text-gray-500 mb-4">Resetting will wipe your character permanently.</p>
                    <button onClick={resetGame} className="w-full bg-red-700 py-3 rounded-lg font-bold hover:bg-red-600 text-white">
                        RESET GAME DATA
                    </button>
                </div>
            </div>
            
            <div className="text-center text-[10px] text-gray-600 mt-6">
                Z-OS Version 1.2
            </div>
        </div>
    );
};

// --- NEW SIDE STORY APP ---
const SideStoryApp = ({ player, startBattle, back }: { player: PlayerState, startBattle: (e: Enemy, ctx: 'story' | 'side') => void, back: () => void }) => {
    return (
        <div className="p-6 min-h-full bg-emerald-900/20">
             <BackButton onClick={back} />
             <h2 className="text-2xl font-bold text-center mb-6 mt-2">Side Missions</h2>
             <div className="space-y-4">
                 {SIDE_MISSIONS.map((mission) => {
                     const isUnlocked = player.level >= mission.levelReq;
                     
                     return (
                         <div key={mission.id} className={`p-4 rounded-xl border ${!isUnlocked ? 'bg-gray-900 border-gray-800 opacity-50' : 'bg-gray-800 border-emerald-500/50'}`}>
                             <div className="flex justify-between items-center">
                                 <div>
                                     <h3 className="font-bold text-lg">{mission.title}</h3>
                                     <p className="text-xs text-gray-400">{mission.description}</p>
                                     <div className="flex gap-2 mt-1">
                                        <span className="text-[10px] bg-black/50 px-2 py-0.5 rounded text-gray-300">Target: {mission.enemy.name}</span>
                                        <span className="text-[10px] bg-black/50 px-2 py-0.5 rounded text-yellow-500">Rec. Lvl: {mission.levelReq}</span>
                                     </div>
                                 </div>
                                 {isUnlocked ? (
                                     <button 
                                        onClick={() => startBattle(mission.enemy, 'side')}
                                        className="bg-emerald-600 px-4 py-2 rounded-lg text-sm font-bold hover:bg-emerald-500 shadow-emerald-900 shadow-lg"
                                     >
                                         START
                                     </button>
                                 ) : (
                                    <div className="text-xs text-gray-500 font-bold px-2">Lvl {mission.levelReq}+</div>
                                 )}
                             </div>
                         </div>
                     );
                 })}
             </div>
        </div>
    );
};

// --- NEW INVENTORY APP ---
const InventoryApp = ({ player, setPlayer, back }: { player: PlayerState, setPlayer: any, back: () => void }) => {
  const [filter, setFilter] = useState<'All' | 'Sword' | 'Equipment' | 'Food'>('All');

  const equip = (item: Item) => {
    if (item.type === 'Sword') {
      setPlayer((p: PlayerState) => ({ ...p, equippedWeapon: p.equippedWeapon?.id === item.id ? null : item }));
    } else if (item.type === 'Equipment') {
      setPlayer((p: PlayerState) => ({ ...p, equippedArmor: p.equippedArmor?.id === item.id ? null : item }));
    }
  };

  const consume = (item: Item) => {
    // Apply effect logic here (simplified)
    setPlayer((p: PlayerState) => {
      let newState = { ...p };
      if (item.statBoost) {
         if (item.statBoost.stat === 'hp') newState.hp = Math.min(newState.maxHp, newState.hp + item.statBoost.amount);
         if (item.statBoost.stat === 'ki') newState.ki = Math.min(newState.maxKi, newState.ki + item.statBoost.amount);
         // Permanent boosts handled in shop for now, or could handle here if "inventory item" is perm.
         if (item.statBoost.isPermanent) {
            if (item.statBoost.stat === 'hp') newState.maxHp += item.statBoost.amount;
            if (item.statBoost.stat === 'ki') newState.maxKi += item.statBoost.amount;
            if (item.statBoost.stat === 'str') newState.str += item.statBoost.amount;
            if (item.statBoost.stat === 'agi') newState.agi += item.statBoost.amount;
         }
      }
      // Remove 1 instance
      const idx = newState.inventory.findIndex(i => i.id === item.id);
      if (idx > -1) newState.inventory.splice(idx, 1);
      return newState;
    });
  };

  const filteredItems = player.inventory.filter(i => filter === 'All' ? true : i.type === filter);

  return (
    <div className="p-6 min-h-full bg-teal-900/20 flex flex-col">
      <BackButton onClick={back} />
      <h2 className="text-2xl font-bold text-center mb-6 mt-2">Inventory</h2>

      {/* Equipment Slots */}
      <div className="flex gap-2 mb-6">
        <div className="flex-1 bg-gray-800 p-3 rounded-lg border border-gray-600">
           <span className="text-[10px] uppercase text-gray-400">Weapon</span>
           <div className="font-bold text-sm truncate">{player.equippedWeapon?.name || "None"}</div>
        </div>
        <div className="flex-1 bg-gray-800 p-3 rounded-lg border border-gray-600">
           <span className="text-[10px] uppercase text-gray-400">Armor</span>
           <div className="font-bold text-sm truncate">{player.equippedArmor?.name || "None"}</div>
        </div>
      </div>

      <div className="flex gap-2 mb-4 overflow-x-auto scrollbar-hide">
         {['All', 'Sword', 'Equipment', 'Food'].map(f => (
           <button key={f} onClick={() => setFilter(f as any)} className={`px-3 py-1 rounded-full text-xs font-bold ${filter === f ? 'bg-teal-600' : 'bg-gray-800'}`}>
             {f}
           </button>
         ))}
      </div>

      <div className="space-y-2 pb-4">
        {filteredItems.length === 0 && <div className="text-center text-gray-500 py-10">Empty Bag</div>}
        {filteredItems.map((item, i) => (
          <div key={i} className="bg-gray-800 p-3 rounded-lg border border-gray-700 flex justify-between items-center">
             <div>
                <div className="font-bold text-sm">{item.name}</div>
                <div className="text-[10px] text-gray-400">{item.description}</div>
             </div>
             {item.type === 'Food' || item.type === 'XP Boost' ? (
                <button onClick={() => consume(item)} className="bg-green-600 px-3 py-1 rounded text-xs font-bold">Use</button>
             ) : (
                <button 
                  onClick={() => equip(item)} 
                  className={`px-3 py-1 rounded text-xs font-bold ${
                    (player.equippedWeapon?.id === item.id || player.equippedArmor?.id === item.id) 
                    ? 'bg-red-600' 
                    : 'bg-blue-600'
                  }`}
                >
                  {(player.equippedWeapon?.id === item.id || player.equippedArmor?.id === item.id) ? 'Unequip' : 'Equip'}
                </button>
             )}
          </div>
        ))}
      </div>
    </div>
  );
};

// --- NEW FORMS APP ---
const FormsApp = ({ player, setPlayer, back }: { player: PlayerState, setPlayer: any, back: () => void }) => {
    
    // Auto-Unlock logic (simplified check on render)
    useEffect(() => {
        const unlockable = FORMS.filter(f => 
            player.level >= f.levelReq && 
            (!f.raceReq || f.raceReq === player.race.name) &&
            !player.unlockedForms.includes(f.id)
        );
        if (unlockable.length > 0) {
            setPlayer(p => ({...p, unlockedForms: [...p.unlockedForms, ...unlockable.map(u => u.id)]}));
        }
    }, [player.level, player.race]);

    const toggleForm = (form: Form) => {
        setPlayer((p: PlayerState) => ({
            ...p,
            activeForm: p.activeForm?.id === form.id ? null : form
        }));
    };

    return (
        <div className="p-6 min-h-full bg-yellow-900/20 flex flex-col">
          <BackButton onClick={back} />
          <h2 className="text-2xl font-bold text-center mb-6 mt-2">Transformations</h2>
          
          <div className="space-y-3">
             {FORMS.map(form => {
                 const isUnlocked = player.unlockedForms.includes(form.id);
                 const isActive = player.activeForm?.id === form.id;
                 
                 // Hide unrelated races forms completely? Or show as locked? Let's hide unrelated to keep list clean
                 if (form.raceReq && form.raceReq !== player.race.name) return null;

                 return (
                     <div key={form.id} className={`p-4 rounded-xl border ${isUnlocked ? 'bg-gray-800 border-yellow-600' : 'bg-gray-900 border-gray-800 opacity-60'}`}>
                         <div className="flex justify-between items-start">
                             <div>
                                 <h3 className={`font-bold text-lg ${isActive ? 'text-yellow-400 animate-pulse' : 'text-white'}`}>{form.name}</h3>
                                 <p className="text-xs text-gray-400">{form.description}</p>
                                 <div className="mt-2 text-[10px] text-gray-500 uppercase">
                                     Req: Lvl {form.levelReq} • Drain: {form.drain} {form.drainType}
                                 </div>
                             </div>
                             {isUnlocked ? (
                                 <button 
                                    onClick={() => toggleForm(form)}
                                    className={`px-4 py-2 rounded-lg text-xs font-bold ${isActive ? 'bg-red-600' : 'bg-yellow-600 text-black'}`}
                                 >
                                     {isActive ? 'DEACTIVATE' : 'ACTIVATE'}
                                 </button>
                             ) : (
                                 <Lock className="text-gray-600" />
                             )}
                         </div>
                     </div>
                 );
             })}
          </div>
        </div>
    );
};

// --- UPDATED STATUS APP ---
const StatusApp = ({ player, setPlayer, bp, back }: { player: PlayerState, setPlayer: any, bp: number, back: () => void }) => {
  
  const upgradeStat = (stat: 'str' | 'agi' | 'maxHp' | 'maxKi') => {
      if (player.statPoints > 0) {
          setPlayer(p => ({
              ...p,
              statPoints: p.statPoints - 1,
              [stat]: p[stat] + (stat.includes('max') ? 10 : 1) // 10 per point for HP/Ki, 1 for Str/Agi
          }));
      }
  };

  return (
    <div className="p-6 min-h-full bg-slate-900 flex flex-col">
      <BackButton onClick={back} />
      <h2 className="text-2xl font-bold text-center mb-2 mt-2">Status</h2>
      <div className="text-center text-xs text-blue-400 mb-6 uppercase tracking-widest font-bold">System ID: {player.name}</div>

      <div className="flex-1 space-y-6">
          
          {/* Main Card */}
          <div className="bg-gray-800/50 p-4 rounded-2xl border border-gray-700 relative overflow-hidden">
             <div className="absolute top-0 right-0 p-4 opacity-10"><UserCircle size={100}/></div>
             <div className="relative z-10">
                <div className="text-3xl font-bold font-scouter text-green-400">{bp.toLocaleString()} <span className="text-xs text-gray-500">BP</span></div>
                <div className="mt-2 flex gap-2 text-xs">
                    <span className="bg-blue-900 px-2 py-1 rounded text-blue-200 border border-blue-700">{player.race.name}</span>
                    <span className="bg-yellow-900 px-2 py-1 rounded text-yellow-200 border border-yellow-700">{player.clan.name}</span>
                    <span className="bg-purple-900 px-2 py-1 rounded text-purple-200 border border-purple-700">{player.trait.name}</span>
                </div>
             </div>
          </div>

          {/* Stats Grid */}
          <div className="bg-gray-800 p-4 rounded-2xl border border-gray-700">
             <div className="flex justify-between items-center mb-4">
                 <h3 className="font-bold text-gray-300">Attributes</h3>
                 {player.statPoints > 0 && <span className="text-xs text-yellow-400 font-bold">{player.statPoints} Points Available</span>}
             </div>
             
             <div className="space-y-4">
                <EditableStat label="Strength" value={player.str} canUpgrade={player.statPoints > 0} onUpgrade={() => upgradeStat('str')} color="text-red-400" />
                <EditableStat label="Agility" value={player.agi} canUpgrade={player.statPoints > 0} onUpgrade={() => upgradeStat('agi')} color="text-yellow-400" />
                <EditableStat label="Max Ki" value={player.maxKi} canUpgrade={player.statPoints > 0} onUpgrade={() => upgradeStat('maxKi')} color="text-blue-400" />
                <EditableStat label="Max HP" value={player.maxHp} canUpgrade={player.statPoints > 0} onUpgrade={() => upgradeStat('maxHp')} color="text-green-400" />
             </div>
          </div>

          {/* Equipment Preview */}
          <div className="bg-gray-800 p-4 rounded-2xl border border-gray-700 flex justify-between text-xs">
              <div>
                  <span className="block text-gray-500 mb-1">Weapon</span>
                  <span className="font-bold">{player.equippedWeapon?.name || "Unarmed"}</span>
              </div>
              <div className="text-right">
                  <span className="block text-gray-500 mb-1">Armor</span>
                  <span className="font-bold">{player.equippedArmor?.name || "Basic Clothes"}</span>
              </div>
          </div>
      </div>
    </div>
  );
};

const EditableStat = ({ label, value, canUpgrade, onUpgrade, color }: any) => (
    <div className="flex items-center justify-between">
        <span className="text-gray-400 text-sm font-medium w-20">{label}</span>
        <div className="flex-1 h-2 bg-gray-700 rounded-full mx-3 overflow-hidden">
             <div className={`h-full bg-current ${color}`} style={{ width: `${Math.min(100, value/2)}%` }}></div>
        </div>
        <div className="flex items-center gap-3 w-16 justify-end">
            <span className={`font-mono font-bold ${color}`}>{value}</span>
            {canUpgrade && (
                <button onClick={onUpgrade} className="text-green-500 hover:text-green-400">
                    <PlusCircle size={16} />
                </button>
            )}
        </div>
    </div>
);

// --- UPDATED MENU APP ---
const MenuApp = ({ player, bp, back }: { player: PlayerState, bp: number, back: () => void }) => {
    // Helper to format trait effect
    const traitEffect = player.trait.effect;
    const traitDesc = `${traitEffect.stat.toUpperCase()} x${traitEffect.multiplier}`;

    return (
    <div className="p-6 min-h-full bg-gray-900 flex flex-col overflow-y-auto">
      <BackButton onClick={back} />
      <h2 className="text-2xl font-bold text-center mb-6 mt-2 font-scouter text-blue-400">PROFILE</h2>
      
      {/* Identity Card */}
      <div className="bg-gray-800 p-4 rounded-xl border border-gray-700 mb-4 shadow-lg">
         <div className="flex items-center gap-4">
             <div className="w-16 h-16 bg-gray-700 rounded-full flex items-center justify-center border-2 border-blue-500">
                 <User size={32} className="text-blue-300" />
             </div>
             <div className="flex-1">
                 <div className="font-bold text-xl text-white">{player.name}</div>
                 <div className="text-xs text-blue-300 uppercase tracking-widest">{player.race.name} Warrior</div>
                 <div className="text-sm font-mono text-yellow-400 mt-1">Lvl {player.level}</div>
             </div>
         </div>
         
         {/* XP Bar */}
         <div className="mt-4">
            <div className="flex justify-between text-[10px] text-gray-400 mb-1 uppercase font-bold">
                <span>Experience</span>
                <span>{player.xp} / {player.maxXp}</span>
            </div>
            <div className="w-full bg-gray-900 h-2 rounded-full overflow-hidden border border-gray-700">
                <div className="bg-blue-500 h-full" style={{ width: `${(player.xp / player.maxXp) * 100}%` }}></div>
            </div>
            <div className="text-[10px] text-right text-gray-500 mt-1">Next Level: {player.maxXp - player.xp} XP</div>
         </div>
      </div>

      {/* Stats Grid */}
      <div className="grid grid-cols-2 gap-3 mb-4">
          <div className="bg-gray-800/50 p-3 rounded-lg border border-gray-700">
              <div className="text-[10px] text-gray-500 uppercase">Battle Power</div>
              <div className="text-lg font-mono text-green-400 font-bold">{bp.toLocaleString()}</div>
          </div>
          <div className="bg-gray-800/50 p-3 rounded-lg border border-gray-700">
              <div className="text-[10px] text-gray-500 uppercase">Zeni</div>
              <div className="text-lg font-mono text-yellow-400 font-bold">{player.gold}</div>
          </div>
          <div className="bg-gray-800/50 p-3 rounded-lg border border-gray-700">
              <div className="text-[10px] text-gray-500 uppercase">Strength</div>
              <div className="text-base font-bold text-red-300">{player.str}</div>
          </div>
          <div className="bg-gray-800/50 p-3 rounded-lg border border-gray-700">
              <div className="text-[10px] text-gray-500 uppercase">Agility</div>
              <div className="text-base font-bold text-yellow-300">{player.agi}</div>
          </div>
          <div className="bg-gray-800/50 p-3 rounded-lg border border-gray-700">
              <div className="text-[10px] text-gray-500 uppercase">Max HP</div>
              <div className="text-base font-bold text-green-300">{player.maxHp}</div>
          </div>
          <div className="bg-gray-800/50 p-3 rounded-lg border border-gray-700">
              <div className="text-[10px] text-gray-500 uppercase">Max Ki</div>
              <div className="text-base font-bold text-blue-300">{player.maxKi}</div>
          </div>
      </div>

      {/* Lineage Section */}
      <div className="space-y-3 mb-4">
          <h3 className="text-xs font-bold text-gray-400 uppercase tracking-widest pl-1">Lineage</h3>
          
          {/* Clan */}
          <div className="bg-gray-800 p-3 rounded-lg border border-gray-700 flex justify-between items-center">
              <div>
                  <div className="text-xs text-gray-500">Clan</div>
                  <div className="font-bold text-purple-300">{player.clan.name}</div>
              </div>
              <div className="text-[10px] text-right text-gray-400 grid grid-cols-2 gap-x-2 gap-y-0">
                  <span>HP +{player.clan.hp}</span>
                  <span>Ki +{player.clan.ki}</span>
                  <span>Str +{player.clan.str}</span>
                  <span>Agi +{player.clan.agi}</span>
              </div>
          </div>

          {/* Trait */}
          <div className="bg-gray-800 p-3 rounded-lg border border-gray-700 flex justify-between items-center">
               <div>
                  <div className="text-xs text-gray-500">Trait</div>
                  <div className="font-bold text-orange-300">{player.trait.name}</div>
                  <div className="text-[10px] text-gray-500 italic">{player.trait.description}</div>
              </div>
              <div className="bg-orange-900/30 px-2 py-1 rounded border border-orange-500/30 text-xs text-orange-200 font-mono">
                  {traitDesc}
              </div>
          </div>
      </div>

      {/* Equipment Section */}
      <div className="space-y-3 mb-4">
          <h3 className="text-xs font-bold text-gray-400 uppercase tracking-widest pl-1">Gear</h3>
          
          <div className="bg-gray-800 p-3 rounded-lg border border-gray-700 flex items-center gap-3">
              <div className="bg-gray-900 p-2 rounded">
                 <Sword size={16} className="text-red-400" />
              </div>
              <div className="flex-1">
                  <div className="text-xs text-gray-500">Weapon</div>
                  <div className="font-bold text-sm">{player.equippedWeapon?.name || "Unarmed"}</div>
              </div>
              {player.equippedWeapon?.statBoost && (
                  <div className="text-[10px] text-green-400 bg-green-900/20 px-2 py-1 rounded">
                      +{player.equippedWeapon.statBoost.amount} {player.equippedWeapon.statBoost.stat.toUpperCase()}
                  </div>
              )}
          </div>

          <div className="bg-gray-800 p-3 rounded-lg border border-gray-700 flex items-center gap-3">
              <div className="bg-gray-900 p-2 rounded">
                 <Shield size={16} className="text-blue-400" />
              </div>
              <div className="flex-1">
                  <div className="text-xs text-gray-500">Armor</div>
                  <div className="font-bold text-sm">{player.equippedArmor?.name || "Training Gi"}</div>
              </div>
               {player.equippedArmor?.statBoost && (
                  <div className="text-[10px] text-green-400 bg-green-900/20 px-2 py-1 rounded">
                      +{player.equippedArmor.statBoost.amount} {player.equippedArmor.statBoost.stat.toUpperCase()}
                  </div>
              )}
          </div>
      </div>
    </div>
    );
};

const MenuButton = ({ icon: Icon, label, value }: any) => (
    <div className="bg-gray-800 p-4 rounded-xl border border-gray-700 flex flex-col items-center justify-center">
        <Icon size={20} className="text-gray-500 mb-2" />
        <div className="text-xs text-gray-400 uppercase">{label}</div>
        <div className="font-bold font-mono">{value}</div>
    </div>
);


const AbilitiesApp = ({ player, setPlayer, back }: { player: PlayerState, setPlayer: any, back: () => void }) => {
  const [tab, setTab] = useState<'ki' | 'str'>('ki');

  const equipSkill = (skill: Skill) => {
    const listKey = skill.type === 'Ki' ? 'equippedKiSkills' : 'equippedStrSkills';
    const currentList = player[listKey];
    
    if (currentList.find(s => s.id === skill.id)) {
      // Unequip
      setPlayer((p: PlayerState) => ({
        ...p,
        [listKey]: currentList.filter(s => s.id !== skill.id)
      }));
    } else {
      // Equip
      if (currentList.length >= 4) {
        alert("Max 4 skills equipped!");
        return;
      }
      setPlayer((p: PlayerState) => ({
        ...p,
        [listKey]: [...currentList, skill]
      }));
    }
  };

  const allSkills = tab === 'ki' ? KI_SKILLS : STR_SKILLS;
  const equipped = tab === 'ki' ? player.equippedKiSkills : player.equippedStrSkills;

  return (
    <div className="p-6 min-h-full bg-indigo-900/20 flex flex-col">
      <BackButton onClick={back} />
      <h2 className="text-2xl font-bold text-center mb-6 mt-2">Abilities</h2>
      
      <div className="flex bg-gray-800 rounded-lg p-1 mb-4">
        <button onClick={() => setTab('ki')} className={`flex-1 py-2 rounded text-sm font-bold ${tab === 'ki' ? 'bg-blue-600' : 'text-gray-400'}`}>Ki Arts</button>
        <button onClick={() => setTab('str')} className={`flex-1 py-2 rounded text-sm font-bold ${tab === 'str' ? 'bg-orange-600' : 'text-gray-400'}`}>Martial Arts</button>
      </div>

      <div className="text-xs text-center text-gray-400 mb-4">
        Equipped: {equipped.length} / 4
      </div>

      <div className="space-y-3 pb-4">
        {allSkills.map(skill => {
          const isUnlocked = player.level >= skill.levelReq;
          const isEquipped = !!equipped.find(s => s.id === skill.id);

          return (
            <div key={skill.id} className={`p-3 rounded-lg border flex justify-between items-center ${isUnlocked ? 'bg-gray-800 border-gray-700' : 'bg-gray-900 border-gray-800 opacity-50'}`}>
              <div className="flex-1">
                 <div className="flex items-center gap-2">
                    <span className="font-bold text-sm">{skill.name}</span>
                    {skill.isBuff && <span className="text-[10px] bg-yellow-900 text-yellow-200 px-1 rounded">BUFF</span>}
                 </div>
                 <div className="text-xs text-gray-400">{skill.description}</div>
                 <div className="text-[10px] text-blue-300 mt-1">Lvl {skill.levelReq} • Cost: {skill.kiCost}</div>
              </div>
              {isUnlocked ? (
                <button 
                  onClick={() => equipSkill(skill)}
                  className={`ml-2 px-3 py-1 rounded text-xs font-bold ${isEquipped ? 'bg-red-600' : 'bg-green-600'}`}
                >
                  {isEquipped ? 'Unequip' : 'Equip'}
                </button>
              ) : (
                <Lock size={16} className="text-gray-600 ml-4" />
              )}
            </div>
          );
        })}
      </div>
    </div>
  );
};


const TrainApp = ({ player, setPlayer, gainXp, back }: { player: PlayerState, setPlayer: any, gainXp: (n: number) => void, back: () => void }) => {
    const [training, setTraining] = useState(false);
    const [method, setMethod] = useState('');

    const train = (type: string, xp: number, duration: number) => {
        if (training) return;
        setTraining(true);
        setMethod(type);
        setTimeout(() => {
            gainXp(xp);
            setTraining(false);
            setMethod('');
        }, duration);
    };

    return (
        <div className="p-6 min-h-full bg-orange-900/20">
            <BackButton onClick={back} />
            <h2 className="text-2xl font-bold text-center mb-6 mt-2">Training</h2>
            
            {training ? (
                <div className="flex flex-col items-center justify-center h-64 animate-pulse">
                    <Dumbbell size={64} className="text-orange-500 mb-4" />
                    <p className="text-lg">Training {method}...</p>
                </div>
            ) : (
                <div className="space-y-4">
                    <button onClick={() => train('Shadow Boxing', 20, 1000)} className="w-full bg-gray-800 p-4 rounded-xl flex items-center justify-between hover:bg-gray-700 border border-gray-600 transition hover:border-orange-500">
                        <div className="flex items-center gap-3">
                            <User className="text-gray-400" />
                            <div className="text-left">
                                <div className="font-bold">Shadow Boxing</div>
                                <div className="text-xs text-gray-400">Light workout</div>
                            </div>
                        </div>
                        <span className="text-green-400 font-bold">+20 XP</span>
                    </button>

                    <button onClick={() => train('Dummy Target', 50, 2000)} className="w-full bg-gray-800 p-4 rounded-xl flex items-center justify-between hover:bg-gray-700 border border-gray-600 transition hover:border-orange-500">
                        <div className="flex items-center gap-3">
                            <Activity className="text-blue-400" />
                            <div className="text-left">
                                <div className="font-bold">Dummy Target</div>
                                <div className="text-xs text-gray-400">Target practice</div>
                            </div>
                        </div>
                        <span className="text-green-400 font-bold">+50 XP</span>
                    </button>

                    <button onClick={() => train('Gravity Chamber', 150, 4000)} className="w-full bg-gray-800 p-4 rounded-xl flex items-center justify-between hover:bg-gray-700 border border-gray-600 transition hover:border-orange-500">
                        <div className="flex items-center gap-3">
                            <Zap className="text-yellow-400" />
                            <div className="text-left">
                                <div className="font-bold">Gravity Chamber</div>
                                <div className="text-xs text-gray-400">Intense training</div>
                            </div>
                        </div>
                        <span className="text-green-400 font-bold">+150 XP</span>
                    </button>
                </div>
            )}
        </div>
    );
};

const StoryApp = ({ player, startBattle, back }: { player: PlayerState, startBattle: (e: Enemy) => void, back: () => void }) => {
    return (
        <div className="p-6 min-h-full bg-red-900/20">
             <BackButton onClick={back} />
             <h2 className="text-2xl font-bold text-center mb-6 mt-2">Story Mode</h2>
             <div className="space-y-4">
                 {STORY_ENEMIES.map((enemy, index) => {
                     const isLocked = index > player.storyProgress;
                     const isDefeated = index < player.storyProgress;
                     
                     return (
                         <div key={enemy.id} className={`p-4 rounded-xl border ${isLocked ? 'bg-gray-900 border-gray-800 opacity-50' : 'bg-gray-800 border-red-500/50'}`}>
                             <div className="flex justify-between items-center">
                                 <div>
                                     <h3 className="font-bold text-lg">{enemy.name}</h3>
                                     <p className="text-xs text-gray-400">BP: {(enemy.str * 100).toLocaleString()}</p>
                                 </div>
                                 {isDefeated ? (
                                     <span className="text-green-500 text-sm font-bold">CLEARED</span>
                                 ) : isLocked ? (
                                     <span className="text-gray-500 text-sm">LOCKED</span>
                                 ) : (
                                     <button 
                                        onClick={() => startBattle(enemy)}
                                        className="bg-red-600 px-4 py-2 rounded-lg text-sm font-bold hover:bg-red-500 shadow-red-900 shadow-lg"
                                     >
                                         FIGHT
                                     </button>
                                 )}
                             </div>
                         </div>
                     );
                 })}
             </div>
        </div>
    );
};

const ShopApp = ({ player, setPlayer, back }: { player: PlayerState, setPlayer: any, back: () => void }) => {
    const [filter, setFilter] = useState<'Sword' | 'Equipment' | 'Food' | 'XP Boost'>('Sword');

    const buyItem = (item: Item) => {
        if (player.gold >= item.cost) {
            setPlayer((p: PlayerState) => {
                // Apply instant effects only if it's a permanent passive boost that isn't equip/consumable based (if any exist like this in your logic)
                // BUT for Inventory system, we just add to inventory now.
                // Exception: "Permanent" items from shop usually imply instant consumption on buy OR sitting in inventory.
                // Let's assume everything goes to inventory first.
                return { ...p, gold: p.gold - item.cost, inventory: [...p.inventory, item] };
            });
        } else {
            alert("Not enough Zeni!");
        }
    };

    const filteredItems = SHOP_ITEMS.filter(i => i.type === filter);

    return (
        <div className="p-6 min-h-full bg-purple-900/20 flex flex-col">
             <BackButton onClick={back} />
             <div className="flex justify-between items-center mt-2 mb-6">
                <h2 className="text-2xl font-bold">Shop</h2>
                <div className="text-yellow-400 font-mono font-bold border border-yellow-600 px-2 py-1 rounded bg-black/40">{player.gold} Z</div>
             </div>

             <div className="flex overflow-x-auto gap-2 mb-4 pb-2 scrollbar-hide">
                {['Sword', 'Equipment', 'Food', 'XP Boost'].map((cat: any) => (
                    <button 
                        key={cat} 
                        onClick={() => setFilter(cat)}
                        className={`px-4 py-2 rounded-full whitespace-nowrap text-xs font-bold ${filter === cat ? 'bg-purple-600 text-white' : 'bg-gray-800 text-gray-400'}`}
                    >
                        {cat}
                    </button>
                ))}
             </div>
             
             <div className="space-y-3 pb-10">
                 {filteredItems.map((item) => (
                     <div key={item.id} className="bg-gray-800 p-3 rounded-lg flex justify-between items-center border border-gray-700">
                         <div className="flex-1">
                             <div className="font-bold text-sm text-purple-200">{item.name}</div>
                             <div className="text-xs text-gray-400">{item.description}</div>
                             {item.statBoost && (
                                <div className="text-[10px] text-green-400 mt-1">
                                    Effect: +{item.statBoost.amount} {item.statBoost.stat.toUpperCase()}
                                </div>
                             )}
                         </div>
                         <button 
                            onClick={() => buyItem(item)}
                            className="bg-yellow-600 text-xs px-3 py-2 rounded font-bold ml-2 hover:bg-yellow-500 active:scale-95 text-black min-w-[60px]"
                         >
                             {item.cost}
                         </button>
                     </div>
                 ))}
             </div>
        </div>
    );
};

const CharacterApp = ({ back }: { back: () => void }) => {
    const [messages, setMessages] = useState<{role: 'user' | 'model', text: string}[]>([
        { role: 'model', text: "Yo! I'm Goku. You look strong! Want to grab a bite?" }
    ]);
    const [input, setInput] = useState('');
    const [loading, setLoading] = useState(false);
    const [selectedChar, setSelectedChar] = useState('Goku');

    const sendMessage = async () => {
        if (!input.trim() || loading) return;
        const userMsg = input;
        setMessages(prev => [...prev, { role: 'user', text: userMsg }]);
        setInput('');
        setLoading(true);

        try {
            const ai = new GoogleGenAI({ apiKey: process.env.API_KEY });
            
            const chat = ai.chats.create({
                model: "gemini-2.5-flash",
                config: {
                    systemInstruction: `You are ${selectedChar} from Dragon Ball Z. Keep responses short (under 40 words), casual, and in-character. You are talking to a new Z-Fighter recruit on a phone messenger app.`
                },
                history: messages.map(m => ({ role: m.role, parts: [{ text: m.text }] }))
            });

            const result = await chat.sendMessage({ message: userMsg });
            const response = result.text;
            
            if (response) {
                setMessages(prev => [...prev, { role: 'model', text: response }]);
            }
        } catch (e) {
            setMessages(prev => [...prev, { role: 'model', text: "*Signal lost* (API Error or Missing Key)" }]);
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="flex flex-col h-full bg-gray-900">
            <div className="p-4 bg-gray-800 flex items-center justify-between shadow-md z-10 border-b border-gray-700">
                <BackButton onClick={back} />
                <select 
                    value={selectedChar} 
                    onChange={(e) => { setSelectedChar(e.target.value); setMessages([]); }}
                    className="bg-gray-700 text-white text-sm rounded px-3 py-1 ml-10 focus:outline-none"
                >
                    <option>Goku</option>
                    <option>Vegeta</option>
                    <option>Gohan</option>
                    <option>Piccolo</option>
                    <option>Frieza</option>
                    <option>Cell</option>
                </select>
            </div>
            
            <div className="flex-1 overflow-y-auto p-4 space-y-4">
                {messages.map((m, i) => (
                    <div key={i} className={`flex ${m.role === 'user' ? 'justify-end' : 'justify-start'}`}>
                        <div className={`max-w-[80%] rounded-2xl px-4 py-2 text-sm ${
                            m.role === 'user' ? 'bg-blue-600 text-white rounded-br-none' : 'bg-gray-700 text-gray-200 rounded-bl-none'
                        }`}>
                            {m.text}
                        </div>
                    </div>
                ))}
                {loading && <div className="text-xs text-gray-500 text-center animate-pulse">Opponent is typing...</div>}
            </div>

            <div className="p-3 bg-gray-800 flex gap-2 border-t border-gray-700">
                <input 
                    type="text" 
                    value={input}
                    onChange={(e) => setInput(e.target.value)}
                    onKeyDown={(e) => e.key === 'Enter' && sendMessage()}
                    placeholder={`Message ${selectedChar}...`}
                    className="flex-1 bg-gray-900 rounded-full px-4 py-2 text-sm focus:outline-none focus:ring-1 focus:ring-blue-500 text-white"
                />
                <button onClick={sendMessage} className="bg-blue-600 rounded-full w-10 h-10 flex items-center justify-center hover:bg-blue-500">
                    <Play size={16} fill="white" />
                </button>
            </div>
        </div>
    );
};

const BattleApp = ({ player, enemy, setPlayer, gainXp, onRun, onWin, effectiveStats }: { player: PlayerState, enemy: Enemy, setPlayer: any, gainXp: any, onRun: () => void, onWin: () => void, effectiveStats: any }) => {
    const [enemyHp, setEnemyHp] = useState(enemy.hp);
    const [enemyKi, setEnemyKi] = useState(enemy.ki);
    const [combatLog, setCombatLog] = useState<string[]>(["Battle Start!"]);
    const [turn, setTurn] = useState<'player' | 'enemy' | 'end'>('player');
    const [menu, setMenu] = useState<'main' | 'ki' | 'str'>('main');

    const log = (msg: string) => setCombatLog(prev => [msg, ...prev].slice(0, 4));

    useEffect(() => {
        if (enemyHp <= 0) {
            setTurn('end');
            log(`Defeated ${enemy.name}!`);
            setTimeout(() => onWin(), 1500);
        } else if (player.hp <= 0) {
            setTurn('end');
            log("You were defeated...");
            setTimeout(() => onRun(), 1500); 
        }
    }, [enemyHp, player.hp]);

    const enemyTurn = () => {
        setTurn('enemy');
        setTimeout(() => {
            if (enemyHp > 0) {
                // Enemy Action
                if (enemyKi < 10) {
                    setEnemyKi(k => Math.min(enemy.maxKi, k + 20));
                    log(`${enemy.name} charges Ki!`);
                } else {
                    // Simple dodge chance based on Agi diff
                    const dodgeChance = Math.max(0, (effectiveStats.agi - enemy.str) / 100);
                    if (Math.random() < dodgeChance) {
                        log(`${enemy.name} attacked but you dodged!`);
                    } else {
                        const dmg = Math.max(1, Math.floor(enemy.str * 1.5 - (effectiveStats.agi * 0.2)));
                        setPlayer((p: PlayerState) => ({...p, hp: Math.max(0, p.hp - dmg)}));
                        setEnemyKi(k => Math.max(0, k - 5));
                        log(`${enemy.name} hit you for ${dmg} dmg!`);
                    }
                }
                
                // Form Drain Logic (if player has active form)
                if (player.activeForm) {
                    if (player.activeForm.drainType === 'hp') {
                         setPlayer((p: PlayerState) => ({...p, hp: Math.max(0, p.hp - player.activeForm!.drain)}));
                    } else {
                         setPlayer((p: PlayerState) => {
                             const newKi = p.ki - player.activeForm!.drain;
                             if (newKi <= 0) {
                                 log(`${player.activeForm!.name} wore off!`);
                                 return { ...p, ki: 0, activeForm: null };
                             }
                             return { ...p, ki: newKi };
                         });
                    }
                }

                setTurn('player');
            }
        }, 1000);
    };

    const handleAttack = () => {
        const dmg = Math.max(1, Math.floor(effectiveStats.str * 1.2));
        setEnemyHp(h => h - dmg);
        log(`You hit for ${dmg} dmg!`);
        enemyTurn();
    };

    const handleCharge = () => {
        setPlayer((p: PlayerState) => ({...p, ki: Math.min(effectiveStats.maxKi, p.ki + Math.floor(effectiveStats.maxKi * 0.2))}));
        log("Charged Ki!");
        enemyTurn();
    };

    const useSkill = (skill: Skill) => {
        if (player.ki < skill.kiCost) {
            log("Not enough Ki!");
            return;
        }
        
        setPlayer((p: PlayerState) => ({...p, ki: p.ki - skill.kiCost}));
        
        if (skill.isBuff) {
             if (skill.name.includes("Heal")) {
                 setPlayer((p: PlayerState) => ({...p, hp: Math.min(effectiveStats.maxHp, p.hp + 50)}));
                 log("Healed HP!");
             } else {
                 log(`Used ${skill.name}! (Buff active)`);
             }
        } else {
            let baseDmg = skill.type === 'Ki' ? player.ki : effectiveStats.str; // Use effective stats for scaling
            // Boost ki attacks slightly more with maxKi if using Ki skill
            if (skill.type === 'Ki') baseDmg = Math.floor((player.ki + effectiveStats.maxKi/4));
            
            const dmg = Math.floor(baseDmg * skill.damageMultiplier);
            setEnemyHp(h => h - dmg);
            log(`Used ${skill.name} for ${dmg} dmg!`);
        }
        
        setMenu('main');
        enemyTurn();
    };

    return (
        <div className="flex flex-col h-full bg-slate-900 relative">
            {/* Visual Field */}
            <div className="h-1/2 bg-gradient-to-b from-indigo-900 to-slate-900 relative p-4 flex flex-col justify-between border-b-2 border-yellow-600">
                {/* Enemy Status */}
                <div className="self-end w-3/4">
                    <div className="text-right font-bold text-red-400 font-scouter text-lg">{enemy.name}</div>
                    <div className="relative h-5 bg-gray-800 rounded overflow-hidden border border-gray-600 mb-1">
                        <div className="absolute inset-0 flex items-center justify-center text-[10px] font-bold z-10 text-white shadow-black drop-shadow-md">{enemyHp} / {enemy.maxHp}</div>
                        <div className="h-full bg-red-600 transition-all duration-300" style={{ width: `${(Math.max(0, enemyHp) / enemy.maxHp) * 100}%` }}></div>
                    </div>
                    <div className="relative h-3 bg-gray-800 rounded overflow-hidden border border-gray-600">
                        <div className="absolute inset-0 flex items-center justify-center text-[8px] font-bold z-10 text-white">{enemyKi} / {enemy.maxKi}</div>
                        <div className="h-full bg-purple-500 transition-all duration-300" style={{ width: `${(Math.max(0, enemyKi) / enemy.maxKi) * 100}%` }}></div>
                    </div>
                </div>

                {/* Player Status */}
                <div className="self-start w-3/4">
                    <div className="font-bold text-green-400 font-scouter text-lg flex items-center gap-2">
                        {player.name}
                        {player.activeForm && <span className="text-[10px] bg-yellow-500 text-black px-1 rounded animate-pulse">{player.activeForm.name}</span>}
                    </div>
                    <div className="relative h-5 bg-gray-800 rounded overflow-hidden border border-gray-600 mb-1">
                         <div className="absolute inset-0 flex items-center justify-center text-[10px] font-bold z-10 text-white shadow-black drop-shadow-md">{player.hp} / {effectiveStats.maxHp}</div>
                        <div className="h-full bg-green-500 transition-all duration-300" style={{ width: `${(Math.max(0, player.hp) / effectiveStats.maxHp) * 100}%` }}></div>
                    </div>
                    <div className="relative h-3 bg-gray-800 rounded overflow-hidden border border-gray-600">
                        <div className="absolute inset-0 flex items-center justify-center text-[8px] font-bold z-10 text-white">{player.ki} / {effectiveStats.maxKi}</div>
                        <div className="h-full bg-blue-500 transition-all duration-300" style={{ width: `${(Math.max(0, player.ki) / effectiveStats.maxKi) * 100}%` }}></div>
                    </div>
                </div>
            </div>

            {/* Combat Log */}
            <div className="bg-black/60 p-2 h-24 text-xs font-mono overflow-y-hidden border-b border-gray-700">
                {combatLog.map((l, i) => <div key={i} className={i===0 ? "text-yellow-400 font-bold" : "text-gray-500"}>{l}</div>)}
            </div>

            {/* Controls */}
            <div className="flex-1 bg-gray-900 p-4 grid grid-cols-3 gap-2">
                {turn === 'player' ? (
                    <>
                        {menu === 'main' && (
                            <>
                                <button onClick={handleAttack} className="bg-red-700 rounded-xl font-bold hover:bg-red-600 shadow-lg border-b-4 border-red-900 active:border-b-0 active:translate-y-1">ATK</button>
                                <button onClick={() => setMenu('ki')} className="bg-blue-700 rounded-xl font-bold hover:bg-blue-600 flex flex-col items-center justify-center shadow-lg border-b-4 border-blue-900 active:border-b-0 active:translate-y-1"><Zap size={16} className="mb-1"/>Ki Arts</button>
                                <button onClick={() => setMenu('str')} className="bg-orange-700 rounded-xl font-bold hover:bg-orange-600 flex flex-col items-center justify-center shadow-lg border-b-4 border-orange-900 active:border-b-0 active:translate-y-1"><Dumbbell size={16} className="mb-1"/>Martial</button>
                                <button onClick={handleCharge} className="bg-yellow-600 rounded-xl font-bold hover:bg-yellow-500 col-span-2 shadow-lg border-b-4 border-yellow-800 active:border-b-0 active:translate-y-1 text-black">CHARGE KI</button>
                                <button onClick={onRun} className="bg-gray-700 rounded-xl font-bold hover:bg-gray-600 shadow-lg border-b-4 border-gray-800 active:border-b-0 active:translate-y-1">RUN</button>
                            </>
                        )}
                        {menu === 'ki' && (
                            <>
                                {player.equippedKiSkills.length > 0 ? player.equippedKiSkills.map(s => (
                                    <button key={s.id} onClick={() => useSkill(s)} className="bg-blue-800 text-[10px] p-1 rounded hover:bg-blue-700 border border-blue-500 flex flex-col justify-center items-center">
                                        <span className="font-bold">{s.name}</span>
                                        <span className="text-blue-300">{s.kiCost} Ki</span>
                                    </button>
                                )) : <div className="col-span-3 text-center text-gray-500 text-xs py-2">No Ki Skills Equipped</div>}
                                <button onClick={() => setMenu('main')} className="bg-gray-600 col-span-3 rounded mt-2 py-2 text-xs font-bold">Back</button>
                            </>
                        )}
                         {menu === 'str' && (
                            <>
                                {player.equippedStrSkills.length > 0 ? player.equippedStrSkills.map(s => (
                                    <button key={s.id} onClick={() => useSkill(s)} className="bg-orange-800 text-[10px] p-1 rounded hover:bg-orange-700 border border-orange-500 flex flex-col justify-center items-center">
                                        <span className="font-bold">{s.name}</span>
                                        <span className="text-orange-300">{s.kiCost} Ki</span>
                                    </button>
                                )) : <div className="col-span-3 text-center text-gray-500 text-xs py-2">No Martial Arts Equipped</div>}
                                <button onClick={() => setMenu('main')} className="bg-gray-600 col-span-3 rounded mt-2 py-2 text-xs font-bold">Back</button>
                            </>
                        )}
                    </>
                ) : (
                    <div className="col-span-3 flex items-center justify-center text-red-500 animate-pulse font-bold tracking-widest uppercase">
                        Enemy Turn
                    </div>
                )}
            </div>
        </div>
    );
};