<p align="center"><img src="docs/logo/ripperdoc-banner.png" alt="Ripperdoc" width="720"></p>

# Ripperdoc

Augment your body with cyberware: cybernetic limbs, organ replacements, sensory
implants, and the surgery needed to install them.

Ripperdoc is a NeoForge mod for **Minecraft 1.21.1** and **Minecraft 26.3**. It does
not require Create or any other content mod.

Download the jar for your Minecraft version from the
[releases page](https://github.com/benjaamonti/ripperdoc/releases):
`ripperdoc-<version>+1.21.1.jar` for 1.21.1 or `ripperdoc-<version>+26.3.jar` for 26.3.
Each one only loads on its own version.

## Getting started

Every player gets a **Ripperdoc Field Manual** the first time they join a world (a
server can turn that off). Use it to read about everything below in game; a new one is
crafted from a book and redstone dust.

1. **Find chrome.** Cyberzombies spawn at night like regular zombies and carry
   scavenged implants, which come off them worn and sometimes broken until repaired. Brutes are bigger and carry more. Some wear mirrorshades,
   a biker jacket or a trench coat, or swing a katana.
2. **Take it apart.** Put an implant in the **Engineering Table** and press
   Dismantle to get its components, with a chance of a blueprint if there's paper
   in the paper slot. The **Scanner** slowly studies an implant and may also give
   you its blueprint.
3. **Build your own.** With a blueprint and the components it lists, the
   Engineering Table builds a fresh implant. Keep blueprints in a **Blueprint
   Archive** and spare parts in a **Component Box**.
4. **Go under the knife.** Put down a **Surgery Chamber**: a robotic operating
   room, three blocks wide, high and long, that stretches out ahead of you from the
   block you click. Building one takes a **Robosurgeon**, a machine part only found
   in Nether fortress chests (a Robosurgeon block placed in an older version turns
   back into the item and drops anything it held). Click the screens at the foot of the chamber to pick,
   for each body slot, what to install, remove or replace. Then lie down on the
   table: the arms come down and the surgery runs. The table isn't a bed: it doesn't
   set your spawn point or skip the night, and you can't get off halfway. Only
   something serious stops it: an attack, fire, an explosion, drowning, freezing,
   dying, leaving the game or the machine breaking. Pain from the surgery itself
   (rejection, psychosis) doesn't. Parts you take out (natural ones included) go
   back to your inventory, and you get up at the foot of the machine when it's done.
5. **Operate on a friend.** Click the screens while someone else is on the
   table and the plan is for their body. They agree by lying down themselves; if
   you try to start it, they get a message with what you planned. What comes out of
   their body goes to them, and the parts you brought but didn't use stay in the
   chamber for you to take back. Breaking the chamber drops them.

## How it works

- **Body slots.** Implants go in a body slot (eyes, brain, heart, lungs, lower organs,
  skin, muscles, bones, and each arm, hand, leg and foot). Some slots hold an
  essential part (your eyes, heart, a cyberarm in place of an arm): take it out
  without a replacement and you'll go blind, stop breathing, lose that hand or die. A
  hand with no arm can still use a Surgery Chamber and deal with a ripperdoc, so you can
  always get an arm put back.
- **Energy.** Some implants produce energy (metabolic generator, solarskin,
  cardiovascular coupler), some store it (internal battery, marrow batteries,
  ultradense capacitor) and some need it to work. The metabolic generator only burns
  food for the energy your implants actually use, like walking burns hunger. To top up
  quickly, a **Charge Capsule** (four redstone around a copper ingot makes two) puts 1200
  energy straight into the battery, sleeping through the night fills it, and with a
  metabolic generator every meal gives 100 energy per food point on the spot. Implants without power stop giving
  their bonuses. Cyberlimbs without power still move, so you can always eat, open things
  and reach a charger, but an arm mines at a third of the speed and hits for half (both
  set in the server config), and a leg drags. Parts that keep you alive, like the
  cyberheart, get energy before any upgrade, and after a respawn you have 60 seconds of
  emergency power to get it flowing again. A **Cyberware Charger** fed with FE tops you
  up while you stand on it, and a **Combustion Generator** (iron, copper, a furnace and
  redstone) burns coal, wood or lava into FE and hands it to the blocks around it, so a
  charger needs no other mod.
- **Power sources.** The **Internal Reactor**, rebuilt from a metabolic generator and
  a whole iridium block at the Iridium Forge, gives up to 150 energy a second, enough
  for a body full of chrome. It burns **Iridium Fuel Cells** (360k energy each, two at a
  time) by the energy you draw from it, not by the clock; once the last one is spent it
  stops and **iridium poisoning** turns your hearts purple and hurts you until you load
  another. A full borg's reactor is part of the body, so it needs no cells and never
  poisons you. The **Iridium Arterial Turbine**,
  rebuilt from an arterial turbine with an ingot, makes nothing standing still, 6 a
  second walking, 11 running, swimming, climbing or jumping and 18 while fighting.
- **Humanity.** Every implant costs humanity, and scavenged implants cost more.
  Upgrades mounted in a cyberarm or cyberleg cost no extra humanity, since the limb
  already paid for them. A rare **Memory Engram**, found in ancient city, end city,
  bastion, mansion and stronghold library chests or on a chromed warden, raises your
  maximum humanity for good, up to a cap the server sets.
- **Cyberpsychosis.** Only implants bring it on. Below 25 humanity your mind starts
  playing tricks: the screen glitches and you hear things that aren't there. Below 15
  chromed figures stand behind you and vanish when you look, and nausea, weakness and
  hunger set in. Below 0 the body starts rejecting the chrome. The immunosuppressant
  implant and neuropozyne hold it back for a while. Servers can turn it off, keep only
  the hallucinations, or let the last stage end in a fatal breakdown.
- **Wear.** Implants wear out with use and stop working once fully worn. Repair them
  at an anvil with chrome plating (each one fixes a quarter). Natural parts and the
  parts that replace them (cyberarms, cyberlegs, cybereyes, the cyberheart...) never
  wear, so a worn implant can't leave you without a vital part.
- **Safe surgery.** The chamber won't take out a part you can't live without
  (brain, heart, spine, muscles, lungs) unless you're putting a replacement in, and
  it won't take out an arm or a leg while upgrades are still mounted on it.
- **Monowire.** A hand implant for a cyberarm that fires a monofilament grappling
  line. It anchors to the first block it hits and pulls you toward it, then holds
  you there so you can swing, and reels in or out. Jump during the pull to let go
  and keep the speed. Each shot costs energy, and a fall is forgiven while the line
  holds you.
- **Arm cannon.** A cannon built into a cyberarm with a five-slot magazine. It
  fires nuggets (an instant hit), missiles, fire charges, wind charges, firework
  rockets, TNT or snowballs, and every shot costs energy. It fires the moment you
  click and then recharges like a sword, shown on the attack indicator; missiles,
  rockets and TNT take longer. The ammo stays loaded in the implant, even when it's
  taken out.
- **Arm machine gun.** Takes the cannon's place in a cyberarm and keeps firing arrows,
  or mini missiles, while right-click is held, with no cooldown: twenty arrows or twenty
  mini missiles a second, one energy each. When the selected ammo runs out it moves on
  to the next loaded slot. Its arrows and mini missiles leave no invulnerable time on
  what they hit, so the whole burst lands.
- **Missiles.** Crafted from a titanium ingot, iron, solid-state circuitry and TNT
  (four at a time) for the arm cannon, and mini missiles from a titanium ingot, iron
  nuggets, solid-state circuitry and gunpowder (sixteen at a time) for the machine
  gun. They explode where they hit without hurting the shooter. A mini missile hits for
  4 damage and then blows up for up to 4 more, and its blast breaks blocks; a full
  missile breaks none. The server config can change all of this.
- **Netrunning.** A brain cyberdeck lets you hack implanted players and mobs within
  range and line of sight. Point at a target and press **H** to open the quickhack
  menu: Ping, Reboot Optics, Cripple Movement, Weapon Glitch, Short Circuit, Overheat
  and Shutdown. Each costs RAM, which refills over time, and takes a moment to upload;
  a quickhack that goes after a system needs the target to have an implant there.
  **Breach Protocol** opens a code-matrix puzzle: pick codes one row and column at a
  time to match the daemons, which take down the target's ICE, expose its implants
  (cheaper quickhacks, and Shutdown of a single implant on a player) or crash it.
  A **Firewall**, **Military ICE** or **Black ICE** slows uploads, can block them, and
  Black ICE burns the hacker. A player being hacked sees the upload coming and can
  press **H** to trace it: with a cyberdeck or ICE the hacker is marked, and with a
  cyberdeck the upload is cut off.
- **Cyberlimb tiers.** Cyberarms and cyberlegs come in copper (cheap, no bonuses,
  the most humanity), iron (the standard limb) and titanium (premium: the strongest
  arms and fastest legs, an armor point each and the lowest humanity cost, finished
  in gold). Every hand and foot upgrade fits any tier.
- **Bone frames.** The **Linear Frame** is a powered exoskeleton laced through the
  bones: more health, knockback resistance and digging speed, but slower, and dead
  weight without power. The **Flexible Titanium Skeleton** folds up: sneak against a
  gap one block high to crawl into it, and you stand back up once there's room; it
  also takes a third of the fall damage. Either one can carry a **Titanium Skull**,
  which stops you hurting yourself flying into walls and halves damage from falling
  blocks. The frame and the flexible skeleton can't be installed together.
- **Optics.** **Monovision** replaces both eyes with one visor that has the hudjack
  built in, and **Multioptics** (four builds) replace them with a cluster of lenses.
  Working cyber-optics of any kind shrug off blindness and darkness, and the face shows
  them, glowing while they have power. Three eye modules sit on top of a hudjack or
  monovision: the **Navigation Chip** draws a minimap with your position and heading,
  the **Trajectory Calculator** traces where a drawn bow, charged crossbow, trident or
  anything thrown will land (red when it would hit someone), and the **Biomonitor**
  reads health, armor, hunger, effects and implants off whoever you look at within
  32 blocks; on another player it also shows their humanity and whether they are
  sliding into cyberpsychosis. The original's waypoint database for the navigation chip was left out.
- **Arm weapons.** Hand tools that need a cyberarm behind them and an empty main hand,
  one to a hand. The **Drill Fist** mines anything at diamond pickaxe speed; the
  **Ripper Claw** hits harder, and cyberzombies killed with it give up their implants
  more often; **Heavy Knuckles** are slow and crushing, and landing a hit while falling
  smashes the ground like a mace. **Mantis Blades** come in copper (drains energy from a
  chromed target), iron (knocks down a raised shield) and titanium (faster, and harder on
  wounded targets); the gold, diamond and netherite blades of the original were left out
  so the tiers stay copper, iron and titanium. Beside them, the **Firestarter** sets a
  block or creature alight (sneak and right-click), the **Pneumatic Wrist** adds reach
  and knockback, and the **Arc Cannon** strikes what you aim at with lightning on the same
  right-click as the arm cannon, which it can't share an arm with. The blades, claw, drill,
  cannon prongs and knuckle plating show on the arm.
- **Leg upgrades.** The **Metal Detector** beeps while you walk over metal ore or
  metal blocks up to 15 blocks down, louder the nearer they are (the block tag
  `ripperdoc:metal_detectable` says what counts). **Ocelot Paws** silence your footsteps
  and landings once both legs are cyberlegs, so sculk sensors and wardens don't hear
  you walk.
- **Brain upgrades.** The **Ramdeck** (up to three, next to a cyberdeck) adds 4 RAM
  and faster RAM recovery, and the **Neural Processor** adds 2 RAM, a little attack
  speed and 50% more experience from orbs. **Kerenzikov** sometimes sidesteps a hit;
  **Berserk** sends you into a rage of Strength II and Speed II when you drop to a
  quarter of your health. The two don't fit together. The **Sandevistan** slows time:
  press **Z** and for 6 seconds every mob, projectile and item within 20 blocks moves
  at a quarter of its speed while you don't, other players nearby are weighed down
  with heavy Slowness, your screen takes a green tint and you leave a trail of
  afterimages. It takes 1200 energy and 40 seconds to recover, and it doesn't fit
  beside Kerenzikov or Berserk. The **Eye of Defender** blinks
  you away from projectiles and blows you could dodge, and **IDEM** pulls you out of
  a fight that would leave you near death, into the Nether (or back to the Overworld)
  for 15 seconds before bringing you home.
- **Skin and muscle upgrades.** The **Arterial Turbine** makes energy from your blood
  flow, more the harder you move. **Synthetic Chromatophores** turn you invisible while
  on, the **Interchangeable Faceplate** shows whatever name you gave it (or "Unknown")
  over your head and in the player list, and **Synthetic Setules** let you climb walls
  like a spider: push to climb, sneak to hold on, let go to slide down. **Isothermal
  Plating** keeps you from burning, **EMP Threading** halves lightning and short
  circuits, **Subdermal Armor** and **Metal Plating** (a replacement skin) add armor and
  toughness. **Reinforced Tendons** (over myomer muscles) take a tenth off most hits
  and **Ballistic Gel** takes a third off explosions.
- **Implanted mobs.** Besides cyberzombies, **Cyber Skeletons** (targeting optics: they
  reload faster, rarely miss and aim where you're heading) and armored **EMP Creepers**
  spawn at night. An EMP Creeper's blast is also a pulse that shuts down your implants
  for 8 seconds, drains half your stored energy and shorts you for 2 hearts; EMP
  Threading halves all of it. A quarter of the brutes in a bastion are **Elite Piglin
  Brutes** with chromed arms, either heavy knuckles that throw you back or mantis blades
  that leave you withering. One in ten wardens a shrieker calls up is a **Chromed
  Warden**, a boss whose sensors find you within 16 blocks however quiet or hidden you
  are. It always drops its **Sonar Implant**, which nothing else carries: while you
  sneak, it outlines every living thing within 32 blocks. All of them can be hacked, and
  each may drop one of its implants, scavenged and worn (a third of them broken until
  repaired with chrome plating; the server can turn the wear off). Now and then one
  drops more than one: every other implant it carries has a small extra chance (3% by
  default, `extraImplantDropChance`).
- **Cyber variants.** Now and then a vanilla mob spawns with a chromed companion next to
  it. The vanilla mobs still spawn as always; the variant is added beside them, and each
  chance is in the server config under `variants`:
  - **Cyberhusk** (6%): isothermal plating, so fire and lava don't hurt it and its hits
    set you alight; water doesn't turn it into a zombie.
  - **Cyber Drowned** (6%): swims faster, and its trident gives a shock on every hit.
  - **Chromed Wither Skeleton** (6%): titanium frame, hard to knock back, its wither
    lasts twice as long, and it sometimes drops iridium scrap.
  - **Biohacker Witch** (12%): throws **Rejection** at anyone with implants, which hurts
    an implanted body until it wears off or neuropozyne holds it back. The potions and
    tipped arrows of Rejection are in the creative menu; they can't be brewed.
  - **Mantis Vindicator** (12% of vindicators, raids included): mantis blades instead of
    an axe; its cuts leave you withering.
  - **Netrunner Evoker** (20%): uploads quickhacks into players with implants it can
    see (ICE slows it, black ICE burns it back), and its vexes come as **Drone Vexes**
    whose hits drain a fifth of your stored energy.
  - **Chromed Hoglin** (6%) and **Chromed Zoglin**: titanium tusks and plated hide; out
    of the Nether a chromed hoglin rots into a chromed zoglin, whose adrenaline pump
    kicks in when it's badly hurt.
  - **Scrap Piglin** (5%): barters like any piglin, but its trades sometimes add parts,
    components or a scavenged implant. Out of the Nether it turns into a **Chromed
    Zombified Piglin** (3% on its own), whose pneumatic punches throw you back.
  - **Chromed Polar Bear** (8%): retractable claws and plated hide.
  - **Iridium Golem** (2% beside a village's iron golem, and 10% of clinic bunkers keep
    one in the lab as a hostile security guard): 40% bigger, slow, twice the health and a crushing
    blow. It always drops iridium scrap.

- **Pet implants.** Tamed pets take implants too, with no surgery: use one on your own
  pet. **Pet Armor Plating** adds 8 armor and 2 toughness, the **Pet Titanium Jaw** adds
  4 bite damage (wolves and cats, or whatever the `ripperdoc:pets_that_bite` entity tag
  lists), **Pet Leg Servos** make it 30% faster and the **Pet Nanite Regenerator** heals
  half a heart every 2 seconds. Each pet takes one of each, and wolves and cats show them.
  Shears while sneaking take the last one out; a pet drops its implants when it dies.
- **Ripperdocs.** A ripperdoc wanders in now and then near a player (every 20 minutes
  there's a chance, which rises each time one doesn't show) and stays about two days.
  Trade with them for neuropozyne, chrome plating, components, new implants and pet
  implants. They don't take emeralds or metal, only **scrap**: **Broken Chips**, **Burnt
  Circuits** and **Damaged Cores**, which nothing else uses.
  Hold a small implant and use it on the ripperdoc to get a quote: their fee, the humanity
  you'd have left and what comes out of you. Pay and it goes in on the spot, no surgery
  chamber needed, though you'll be dizzy and slow for a while and street work costs half
  again as much humanity (rounded up, at least 1 more; the implant says "Street work" and
  keeps the extra cost until a Surgery Chamber puts it in again). They only do parts up
  to 5 humanity, and never cyberlimbs, titanium or iridium work, broken parts or anything
  the chamber would refuse. A spawn egg is in the creative tab.
- **Scrapper.** Iron, shears, a grindstone and redstone. Put an implant in (by hand or with
  a hopper) and a few seconds later it comes out as 2 or 3 pieces of scrap; hoppers can
  take the scrap out. A broken implant gives one piece less. The Engineering Table still
  takes implants apart into the components they're built from; the Scrapper is only for
  paying ripperdocs.

  | Tier | What goes in it | Scrapper gives | Install fee | New part |
  |---|---|---|---|---|
  | Basic | up to 2 humanity | 2 chips | 2 chips | 3 chips |
  | Common | 3 to 5 humanity, copper limbs | 3 chips | 4 chips | 6 chips |
  | Advanced | 6 to 9 humanity, iron limbs | 2 chips, 1 circuit | chamber only | 5 chips, 2 circuits |
  | Pro | 10 to 14 humanity | 1 chip, 2 circuits | chamber only | 5 circuits |
  | Elite | 15 humanity or more, anything titanium | 1 chip, 1 circuit, 1 core | chamber only | 3 circuits, 2 cores |
  | Iridium | anything iridium | 1 circuit, 2 cores | chamber only | 5 cores |

  The tier goes by the part's base humanity cost, so a scavenged or military-grade part
  costs the same as a new one. In the server config, `installPriceMultiplier` scales the
  install fee (0 makes it free), `streetInstallMaxHumanity` sets the biggest part a
  ripperdoc puts in (default 5), `streetInstallExtraHumanityPercent` the extra humanity
  (default 50) and `scrapperTicks` how long the Scrapper takes (default 80). Their other
  wares: 2 neuropozyne, 2 chrome plating or any other component for 2 chips, and pet
  implants for 2 chips and a circuit.
- **Clinics.** About half of all villages hide a ripperdoc's clinic: an old medical bunker
  deep under the village. At the edge of the village stands a big abandoned house built in
  the village's own style (plains, desert, savanna, taiga or snowy), with a caved-in roof,
  cobwebs and old furniture. Inside, the floor is torn open over a wide staircase, with iron
  bars round the hole and a broken gate in front of it. The stairs go down to
  an airlock and a long grey corridor, and off it is the clinic itself, with a robotic
  surgery chamber, an engineering table, a parts box, a recovery bed and a chest of
  components, neuropozyne, broken chips and sometimes a scavenged implant. Its ripperdoc
  lives there for good and restocks every day. The rest of the bunker is what's left of a
  rushed implant trial that went wrong: a records office, an old operating room, a lab of
  burst specimen tanks, quarantine cells with a guard booth, a ward, barracks, a store room
  and a generator hall, with logs on the lecterns that tell the story, chests of scavenged
  implants and cyberzombie spawners in the cells and the ward. In every bunker something has
  torn the great door at the end of the corridor open from the other side. Dig or blow
  through the rubble behind it and the old north tunnel leads down to a cave where patient 14
  made its nest, with the bones of the people it caught, the chrome it tore out of them hung
  on the wall, a cyberzombie spawner and a chest with the best loot in the bunker.
  `/locate structure ripperdoc:clinic` finds one; a datapack can change where they appear
  (`data/ripperdoc/tags/worldgen/biome/has_structure/clinic.json`) or how often
  (`data/ripperdoc/worldgen/structure_set/clinic.json`, which uses the same spacing and salt
  as vanilla villages so that each clinic lands next to one). Clinics generated before this
  version stay as they were.
- **Cyberpsychos.** A busy clinic draws attention. Every 8 sales at a clinic, its
  ripperdoc warns anyone nearby, and half a minute later a cyberpsycho shows up 10 to 20
  blocks away (in a bunker clinic it comes in through the airlock), with a boss bar. It's chromed to the eyes: two titanium mantis blades,
  subdermal armor, reinforced tendons and wired reflexes. It lunges across gaps, and below
  half health it goes into a frenzy, faster and hitting harder. The ripperdoc keeps away
  from it. When it dies it drops its neural core, two **military-grade** implants, which cost a
  third less humanity and wear half as fast, 2 to 4 titanium ingots, an iridium ingot,
  3 to 5 broken chips, 1 or 2 burnt circuits and a damaged core, and now and then its **Psycho Drive**: a brain
  implant that can't be built, where every kill heals two hearts and gives you Strength
  and Speed for a few seconds. A spawn egg is in the creative tab.
- **Titanium.** The premium metal. Titanium ore generates in the Overworld from
  y 32 down to bedrock, most of it around y -16, so you'll find it in deepslate more
  often than in stone. It needs an iron pickaxe and drops raw titanium (more with
  Fortune) that smelts into titanium ingots; ingots and raw titanium pack into blocks.
  Everything is tagged under `c:` (`c:ores/titanium`, `c:ingots/titanium`...), so other
  mods' titanium works in the furnace recipes. A datapack can turn the ore off by
  replacing `data/ripperdoc/neoforge/biome_modifier/titanium_ore.json` with
  `{"type": "neoforge:none"}`.
- **Iridium.** The metal past titanium, the way netherite is past diamond. Its ore is
  rarer than ancient debris and only turns up in deepslate below y -48 and in the End
  stone of the outer End islands. It needs a diamond pickaxe and drops itself; smelting
  it gives iridium scrap, and 4 scrap with 4 titanium ingots make an ingot. The **Iridium
  Forge** (4 titanium blocks, 2 iridium ingots, a diamond block and an engineering
  table) works like a smithing table: a titanium cyberarm, cyberleg, mantis blade, skull
  or flexible skeleton plus an ingot gives its iridium version, which is stronger and
  never wears; any other implant that can wear comes out coated in iridium, and never
  wears either. Iridium parts are only made at the forge, never from a blueprint.
- **Full borg.** Past the last of your humanity there's a way out: losing the rest of
  it. Every cyberpsycho drops a **Neural Core**. With a cyberheart, cybereyes, both
  cyberarms and cyberlegs, a titanium (or iridium) skull and flexible skeleton, and 20
  humanity or less, put the core alone in the surgery chamber's plan and lie down on the table.
  The final surgery takes 60 seconds and draws 100 energy a second from your own
  batteries, so you'll want an ultradense capacitor; if they run dry, you die on the
  table, the core is lost and half your wearable chrome burns out. Something serious
  (an attack, fire, an explosion) calls it off and gives you the core back. Then comes the
  **psychosis trial**: five minutes of a mind coming apart, worse every minute.
  The sky turns red and squads of chromed mobs never stop coming (kill one and another
  takes its place, more and nastier as time runs out, every kind of chromed enemy by the
  end, and a chromed warden rising out of the ground with a minute and a half left), while
  the psychosis brings weakness, slowness, hunger, nausea, blackouts, rejection damage every
  few seconds, a broken screen and phantoms, some of which charge you; neuropozyne
  doesn't help. Die and the core is spent; log out and the clock waits for you.
  Survive and you're a **full borg**, for good, through death too: no humanity limit,
  no rejection and no cyberpsychosis, 15 implants per slot instead of 10, no hunger,
  and potions, and effects that mobs put on you, last a quarter as long. An empty battery
  doesn't kill you any more, it shuts you down for 30 seconds, after which you reboot
  on emergency power.
- **Recipes.** What each implant is built from, and taken apart into, lives in
  `data/ripperdoc/recipe/engineering/` as `ripperdoc:engineering` recipes, so a
  datapack can change or add them. With [JEI](https://www.curseforge.com/minecraft/mc-mods/jei)
  installed you can look up both directions; JEI is optional.
- **Radio.** A cranial broadcaster talks to radio beacons. A Radio Kit, or a Radio
  Beacon on top of a tower of Radio Tower Components, reaches further and draws
  Cyberzombies to the area more often.
- **Server config.** `serverconfig/ripperdoc-server.toml` in each world sets max
  humanity, the cap engrams can raise it to and how much each one adds, what mounted
  upgrades cost, the cyberpsychosis mode (off, hallucinations only or full), its
  thresholds and whether the last stage kills, the base energy capacity,
  implants that are disabled on the server, the monowire's range, energy per shot,
  damage and pull speed, the arm cannon's energy per shot, nugget damage and range and
  its two recharge times, the machine gun's energy per round, arrow damage and fire rate,
  the missiles' blast sizes and whether they break blocks or hurt the shooter, the Sandevistan's
  length, cooldown, radius, slowdown, energy and whether it slows players, whether players
  can hack other players, the netrunning range, cyberdeck RAM and RAM refill time, how fast implants wear,
  whether implanted mobs spawn and how often elite brutes and chromed wardens turn up, what happens
  to implants when a player dies (keep them, drop them, or drop them with some worn) and
  whether new players get the field manual, and whether ripperdocs visit, how often,
  what they charge to install, which implants they put in and how much more humanity that costs, after how many sales at a clinic a cyberpsycho comes
  (0 turns them off), and every number of the full borg conversion (or whether it's
  possible at all).

## Controls

| Key | What it does |
|---|---|
| Hold **R** | Opens the cyberware menu: point at an entry and let go of R to switch an implant on or off, change the zoom of the distance enhancer or open the crafting grid of fine manipulators |
| Zoom (unbound) | Cycles the zoom of the distance enhancer |
| Portable crafting (unbound) | Opens the crafting grid of fine manipulators |
| **G** | Fires the monowire from a cyberarm's wrist, or pulls it back |
| **Space** while hanging | Lets go of the monowire with a jump in the direction you look |
| **Mouse wheel** while hanging | Reels the monowire in (up) or out (down) |
| Reel in / Reel out (unbound) | Same as the mouse wheel, as held keys |
| **Right-click** with an empty hand | Fires the arm cannon, or the machine gun while held (sneak to fire at a block instead of using it) |
| **V** | Opens the arm cannon's or machine gun's magazine |
| **B** | Selects the next loaded slot of the arm cannon or machine gun |
| **H** | With a cyberdeck, opens the quickhack menu for the target you point at; while someone hacks you, traces the intrusion |
| **Z** | Switches the Sandevistan on, or off early |
| Move HUD pieces (unbound) | Opens the HUD editor |

All of these can be changed in Options, Controls, Key Binds, under Ripperdoc.

The HUD pieces (the status lines, the biomonitor's readout and the navigation map)
can be dragged anywhere on screen, or hidden with a right-click, in the HUD editor. Open
it from Mods, Ripperdoc, Config, or with its key. Each piece is tied to the nearest corner,
edge or the center when you drop it, so it stays in place on other window sizes and GUI
scales. The same config screen edits the client settings and, in single player, the
server settings.

The client config (`config/ripperdoc-client.toml`) sets how many afterimages a
Sandevistan user leaves (fewer are drawn when the frame rate drops, none below 20
frames a second) and whether your screen is tinted while yours runs.

Humanity and energy are part of the vanilla HUD. As humanity drops, your health hearts
turn to chrome one by one, in step with the humanity lost. With a hudjack, a hudlens or
monovision, stored energy shows as a row of charges just above the food bar, and
notifications (like a dodge from the threat matrix) show with the status lines. A full
borg doesn't eat, so batteries showing the stored energy take the place of the food bar. Cybernetic arms and legs are
drawn on the player, in first person too.

## Commands

| Command | What it does |
|---|---|
| `/ripperdoc info [player]` | Shows installed implants, humanity and energy |
| `/ripperdoc install <players> <implant>` | Installs an implant |
| `/ripperdoc remove <player> <slot> <number>` | Removes an implant and gives it back |
| `/ripperdoc clear <players>` | Removes every implant |
| `/ripperdoc reset <players>` | Gets a stuck player out of trouble: natural body back, implants to the inventory, effects cleared, full health |
| `/ripperdoc energy <players> <amount>` | Sets stored energy |
| `/ripperdoc humanity [players] <bonus>` | Sets the maximum humanity gained from engrams (yourself if no players are given); the server's `humanityCap` still applies |
| `/ripperdoc borg <players> on\|off\|trial` | Makes players full borgs, turns them back, or starts the psychosis trial |

All of them except `info` on yourself need operator permissions.

## Credits

Ripperdoc exists thanks to the mods that came before it:

- **[Cyberware](https://github.com/Flaxbeard/Cyberware)** by **Flaxbeard** (2016,
  Minecraft 1.9.4 – 1.10.2). The original mod and the reason this one exists.
- **[Cybernetics](https://github.com/Perigrine33/Create-Cybernetics)** by **Perigrine33**,
  the modern NeoForge 1.21.1 continuation of Cyberware, with contributions from:
  - Models: Artistic VoidK (HexCore)
  - Sound design: Tar
  - Translations: Roll54, Tenwoc (Ukrainian), hamutaromaru (Japanese),
    InventedReality, Filarin, mrNeon777 (Russian), OrzMirror (Chinese)

  The arm cannon's ammunition and speeds are adapted from its arm cannon,
  the breach puzzle's code-matrix generator from its breach protocol, and the plated
  cyberlimbs, the Linear Frame, the Titanium Skull, Monovision, Multioptics, the Navigation
  Chip, the Trajectory Calculator, the Biomonitor and the arm weapons (Drill Fist,
  Firestarter, Pneumatic Wrist, Ripper Claw, Arc Cannon, Heavy Knuckles and Mantis
  Blades), the Metal Detector, Ocelot Paws and the brain upgrades (Ramdeck, Neural
  Processor, Kerenzikov, Berserk, Eye of Defender and IDEM) and the skin and muscle
  upgrades (Arterial Turbine, Synthetic Chromatophores, Interchangeable Faceplate,
  Isothermal Plating, Subdermal Armor, Synthetic Setules, Metal Plating, EMP Threading,
  Reinforced Tendons and Ballistic Gel) from its implants of the same name. The monovision and multioptics face
  textures, the arm weapon and ocelot paw models and their textures, and the metal
  detector's beeping are its own.
- **[Yori3o's Grappling Hooks](https://github.com/yori3o/Yori3osGrapplingHooks)** by **yori3o**.
  The monowire's swinging, reeling and jump-off are adapted from its hook physics.

See [LICENSE](LICENSE) for the license and third-party notices.

## Building

The mod is built for Minecraft 1.21.1 and 26.3 from the same sources, using
[Stonecutter](https://stonecutter.kikugie.dev). Gradle itself must run on JDK 25;
it downloads the JDK each Minecraft version needs (21 for 1.21.1, 25 for 26.3).

```sh
./gradlew buildAll                  # both jars, in versions/<version>/build/libs/
./gradlew :1.21.1:build             # one version only (unit tests included)
./gradlew :26.3:runClient           # launch the game with the mod
./gradlew :1.21.1:runGameTestServer # in-game tests for one version
./gradlew gameTestAll               # in-game tests for every version
```

The code in `src/` is written for 1.21.1. Where 26.3 needs something different,
the 26.3 variant sits next to it in a version comment:

```java
//? if >=26.3 {
/*level.sendOverlayMessage(text);
*///?} else {
player.displayClientMessage(text, true);
//?}
```

To edit the code as 26.3, run `./gradlew "Set active project to 26.3"`, and run
`./gradlew "Reset active project"` before committing. Renames that apply to
the whole code base (such as `ResourceLocation` → `Identifier`) are listed once in
`build.gradle.kts` instead of in each file.
