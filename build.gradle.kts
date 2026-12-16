import java.nio.ByteBuffer
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

plugins {
    `java-library`
    idea
    id("net.neoforged.moddev") version "2.0.150"
}

fun prop(key: String): String = property(key).toString()

val modId = prop("mod_id")
// The Minecraft version this subproject builds for (versions/<version>), set up by Stonecutter.
val mc = stonecutter.current.parsed

version = "${prop("mod_version")}+${prop("minecraft_version")}"
group = prop("mod_group_id")

base {
    archivesName = modId
}

// Renames between Minecraft versions, applied to the whole code base. The code in src/ uses
// the 1.21.1 names; Stonecutter swaps them when it builds a newer version. Each pair must
// stay unique in both directions, so a name never stands for two different things. Code written
// only for a newer version (in a version comment) uses the 1.21.1 names too, so switching the
// active version and back gives the same text.
stonecutter {
    replacements {
        string(mc >= "26.3") {
            // Classes that moved to another package.
            for ((old, new) in listOf(
                "client.model.PlayerModel" to "client.model.player.PlayerModel",
                "client.model.ZombieModel" to "client.model.monster.zombie.ZombieModel",
                "client.resources.PlayerSkin" to "world.entity.player.PlayerSkin",
                "world.entity.animal.Cow;" to "world.entity.animal.cow.Cow;",
                "world.entity.animal.Parrot;" to "world.entity.animal.parrot.Parrot;",
                "world.entity.animal.Pig;" to "world.entity.animal.pig.Pig;",
                "world.entity.animal.Wolf;" to "world.entity.animal.wolf.Wolf;",
                "world.entity.animal.horse.AbstractHorse" to "world.entity.animal.equine.AbstractHorse",
                "world.entity.animal.IronGolem;" to "world.entity.animal.golem.IronGolem;",
                "world.entity.animal.PolarBear;" to "world.entity.animal.polarbear.PolarBear;",
                "world.entity.monster.Drowned;" to "world.entity.monster.zombie.Drowned;",
                "world.entity.monster.Evoker;" to "world.entity.monster.illager.Evoker;",
                "world.entity.monster.Husk;" to "world.entity.monster.zombie.Husk;",
                "world.entity.monster.WitherSkeleton;" to "world.entity.monster.skeleton.WitherSkeleton;",
                "world.entity.projectile.ThrownTrident;" to "world.entity.projectile.arrow.ThrownTrident;",
                "world.entity.monster.AbstractSkeleton" to "world.entity.monster.skeleton.AbstractSkeleton",
                "world.entity.monster.Skeleton;" to "world.entity.monster.skeleton.Skeleton;",
                "world.entity.monster.Pillager" to "world.entity.monster.illager.Pillager",
                "world.entity.monster.Vindicator" to "world.entity.monster.illager.Vindicator",
                "world.entity.monster.Zombie;" to "world.entity.monster.zombie.Zombie;",
                "world.entity.monster.ZombifiedPiglin" to "world.entity.monster.zombie.ZombifiedPiglin",
                "world.entity.npc.AbstractVillager" to "world.entity.npc.villager.AbstractVillager",
                "world.entity.projectile.AbstractArrow" to "world.entity.projectile.arrow.AbstractArrow",
                "world.entity.projectile.Arrow;" to "world.entity.projectile.arrow.Arrow;",
                "world.entity.projectile.SmallFireball" to "world.entity.projectile.hurtingprojectile.SmallFireball",
                "world.entity.projectile.windcharge.WindCharge" to "world.entity.projectile.hurtingprojectile.windcharge.WindCharge",
                "world.entity.projectile.ThrowableItemProjectile" to "world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile",
                "world.level.GameRules;" to "world.level.gamerules.GameRules;",
                "client.renderer.RenderType;" to "client.renderer.rendertype.RenderType;",
            )) replace("net.minecraft.$old", "net.minecraft.$new")
            // Classes that were renamed.
            replace("ResourceLocation", "Identifier")
            replace("MobSpawnType", "EntitySpawnReason")
            replace("PushReaction.BLOCK", "PushReaction.IMMOVEABLE")
            replace("PushReaction.NORMAL", "PushReaction.PUSH_PULL")
            replace("PushReaction.DESTROY", "PushReaction.POPPED")
            for ((old, new) in listOf(
                "CONFUSION" to "NAUSEA", "DAMAGE_BOOST" to "STRENGTH", "DAMAGE_RESISTANCE" to "RESISTANCE",
                "DIG_SLOWDOWN" to "MINING_FATIGUE", "DIG_SPEED" to "HASTE", "MOVEMENT_SLOWDOWN" to "SLOWNESS",
                "MOVEMENT_SPEED" to "SPEED",
            )) replace("MobEffects.$old", "MobEffects.$new")
            // NeoForge's slot-based item handlers and energy storage are gone; the mod keeps small
            // versions of them in its compat package.
            replace("net.neoforged.neoforge.items.", "com.benjaamonti.ripperdoc.compat.items.")
            // Game tests are registry entries now; the tests keep their annotations, read by the gametest compat package.
            replace("import net.minecraft.gametest.framework.GameTest;", "import com.benjaamonti.ripperdoc.gametest.compat.GameTest;")
            replace("net.neoforged.neoforge.gametest.GameTestHolder", "com.benjaamonti.ripperdoc.gametest.compat.GameTestHolder")
            replace("net.neoforged.neoforge.gametest.PrefixGameTestTemplate", "com.benjaamonti.ripperdoc.gametest.compat.PrefixGameTestTemplate")
            // Mock players only take damage once their client has loaded.
            replace("helper.makeMockServerPlayerInLevel()", "com.benjaamonti.ripperdoc.gametest.compat.MockPlayers.inLevel(helper)")
            replace("net.neoforged.neoforge.energy.EnergyStorage", "com.benjaamonti.ripperdoc.compat.energy.EnergyStorage")
            replace("Capabilities.EnergyStorage.BLOCK", "Capabilities.Energy.BLOCK")
            replace("DataComponentInput", "net.minecraft.core.component.DataComponentGetter")
            // Methods that were renamed.
            replace("PacketDistributor.sendToServer(", "net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(")
            replace("InputConstants.Type.KEYSYM", "InputConstants.Type.KEYBOARD")
            replace(".moveTo(", ".snapTo(")
            replace("restrictTo(", "setHomeTo(")
            replace(".getMinBuildHeight()", ".getMinY()")
            replace(".getMaxBuildHeight()", ".getMaxY() + 1")
            replace("s -> s.hasPermission(2)", "Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)")
            replace(".hurtMarked", ".syncVelocity")
            replace("inventory.getSelected()", "inventory.getSelectedItem()")
            replace("ClientboundSetCarriedItemPacket", "ClientboundSetHeldSlotPacket")
            replace(".isDay()", ".isBrightOutside()")
            replace("getBoolean(GameRules.RULE_KEEPINVENTORY)", "get(GameRules.KEEP_INVENTORY)")
            replace("getBoolean(GameRules.RULE_DOMOBSPAWNING)", "get(GameRules.SPAWN_MOBS)")
            replace(".dimension().location()", ".dimension().identifier()")
            replace("ResourceKey::location", "ResourceKey::identifier")
            replace("hasImpulse = true", "needsSync = true")
            replace("ModConfig.Type.SERVER", "ModConfig.Type.SYNCED")
            replace("Direction.getNearest(", "Direction.getApproximateNearest(")
            replace("inventory.items", "inventory.getNonEquipmentItems()")
            replace("server.tell(new TickTask", "server.schedule(new TickTask")
            replace("RecipeIngredientRole.CATALYST", "RecipeIngredientRole.CRAFTING_STATION")
            // Screens and the HUD.
            replace("LayeredDraw.Layer", "net.neoforged.neoforge.client.gui.GuiLayer")
            replace("RenderBlockScreenEffectEvent", "ExtractBlockScreenEffectEvent")
            replace(".mulPose(Axis.", ".rotate(Axis.")
            replace("Gui.HeartType", "net.minecraft.client.gui.Hud.HeartType")
            replace("Screen.hasShiftDown()", "net.minecraft.client.Minecraft.getInstance().hasShiftDown()")
            replace("super.renderLabels(", "super.extractLabels(")
            replace("void renderLabels(", "void extractLabels(")
            replace("void renderErrorIcon(", "void extractErrorIcon(")
            replace("super.renderBackground(", "super.extractBackground(")
            replace("void renderBackground(", "void extractBackground(")
            replace("super.renderTooltip(graphics, ", "super.extractTooltip(graphics, ")
            replace("protected void renderTooltip(", "protected void extractTooltip(")
        }
        // Overlay messages to the player have their own method; a call can run over several lines.
        regex(mc >= "26.3") {
            replace("""\.displayClientMessage\(([^;]*),\s*true\);""", ".sendOverlayMessage($1);",
                    """\.sendOverlayMessage\(([^;]*)\);""", ".displayClientMessage($1, true);")
            // Registry lookups by id return the entry itself under getValue.
            replace("""(BuiltInRegistries\.[A-Z_]+)\.get\(""", "$1.getValue(",
                    """(BuiltInRegistries\.[A-Z_]+)\.getValue\(""", "$1.get(")
            // NBT getters return Optional now; the ...Or forms keep the old defaults. They match
            // only a quoted key or a constant name, which is how this mod reads saved data.
            val key = "(\"[^\"]*\"|[A-Z][A-Z0-9_]*)"
            for ((type, default) in listOf(
                "Int" to "0", "Long" to "0L", "Boolean" to "false", "Double" to "0.0", "Float" to "0f", "String" to "\"\"",
            )) replace("""\.get$type\($key\)""", ".get${type}Or($1, $default)",
                       """\.get${type}Or\($key, ${Regex.escape(default)}\)""", ".get$type($1)")
            replace("""\.getCompound\($key\)""", ".getCompoundOrEmpty($1)",
                    """\.getCompoundOrEmpty\($key\)""", ".getCompound($1)")
            // The damage cooldown is private, behind a getter and a setter.
            replace("""\.invulnerableTime = ([^;]+);""", ".setInvulnerableTime($1);",
                    """\.setInvulnerableTime\(([^;]+)\);""", ".invulnerableTime = $1;")
            replace("""\.invulnerableTime\b(?!\s*=)""", ".getInvulnerableTime()",
                    """\.getInvulnerableTime\(\)""", ".invulnerableTime")
            // Tooltip lines go to a consumer; TooltipList lets the old list-based code feed it.
            replace("""appendHoverText\(ItemStack (\w+), (\w+\.)?TooltipContext (\w+), List<Component> (\w+), TooltipFlag (\w+)\) \{""",
                    "appendHoverText(ItemStack $1, $2TooltipContext $3, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> $4Sink, TooltipFlag $5) { List<Component> $4 = new com.benjaamonti.ripperdoc.compat.TooltipList($4Sink);",
                    """appendHoverText\(ItemStack (\w+), (\w+\.)?TooltipContext (\w+), net\.minecraft\.world\.item\.component\.TooltipDisplay display, java\.util\.function\.Consumer<Component> (\w+)Sink, TooltipFlag (\w+)\) \{ List<Component> \4 = new com\.benjaamonti\.ripperdoc\.compat\.TooltipList\(\4Sink\);""",
                    "appendHoverText(ItemStack $1, $2TooltipContext $3, List<Component> $4, TooltipFlag $5) {")
            // Dyed blocks and items are grouped by color, and copper blocks by how weathered they are.
            val color = "(WHITE|ORANGE|MAGENTA|LIGHT_BLUE|YELLOW|LIME|PINK|LIGHT_GRAY|GRAY|CYAN|PURPLE|BLUE|BROWN|GREEN|RED|BLACK)"
            val dyed = "(BANNER|BED|CARPET|CONCRETE_POWDER|CONCRETE|STAINED_GLASS_PANE|STAINED_GLASS|WOOL|DYE)"
            replace("""(Blocks|Items)\.${color}_$dyed\b""", "$1.$3.pick(net.minecraft.world.item.DyeColor.$2)",
                    """(Blocks|Items)\.$dyed\.pick\(net\.minecraft\.world\.item\.DyeColor\.$color\)""", "$1.$3_$2")
            replace("""Blocks\.LIGHTNING_ROD\b(?!\.weathering)""", "Blocks.LIGHTNING_ROD.weathering().unaffected()",
                    """Blocks\.LIGHTNING_ROD\.weathering\(\)\.unaffected\(\)""", "Blocks.LIGHTNING_ROD")
            // Entities save through ValueOutput and load through ValueInput.
            replace("""addAdditionalSaveData\(CompoundTag (\w+)\)""", "addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput $1)",
                    """addAdditionalSaveData\(net\.minecraft\.world\.level\.storage\.ValueOutput (\w+)\)""", "addAdditionalSaveData(CompoundTag $1)")
            replace("""readAdditionalSaveData\(CompoundTag (\w+)\)""", "readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput $1)",
                    """readAdditionalSaveData\(net\.minecraft\.world\.level\.storage\.ValueInput (\w+)\)""", "readAdditionalSaveData(CompoundTag $1)")
            // Moving items for a player on the server says the client didn't predict it.
            val args = "([^()]*(?:\\([^()]*\\)[^()]*)*)"
            replace("""\.placeItemBackInInventory\($args\)""", ".placeItemBackInInventory($1, net.minecraft.util.Prediction.SERVER_ONLY)",
                    """\.placeItemBackInInventory\((.*?), net\.minecraft\.util\.Prediction\.SERVER_ONLY\)""", ".placeItemBackInInventory($1)")
            replace("""player\.drop\($args, (true|false)\)""", "player.drop($1, $2, net.minecraft.util.Prediction.SERVER_ONLY)",
                    """player\.drop\((.*?), (true|false), net\.minecraft\.util\.Prediction\.SERVER_ONLY\)""", "player.drop($1, $2)")
            // The selected hotbar slot is private.
            replace("""inventory\.selected = ([^;]+);""", "inventory.setSelectedSlot($1);",
                    """inventory\.setSelectedSlot\(([^;]+)\);""", "inventory.selected = $1;")
            replace("""inventory\.selected\b(?!\s*=)""", "inventory.getSelectedSlot()",
                    """inventory\.getSelectedSlot\(\)""", "inventory.selected")
            replace("""\bUseAnim\b""", "ItemUseAnimation", """\bItemUseAnimation\b""", "UseAnim")
            // A server player's level() is already the ServerLevel.
            replace("""ServerLevel (\w+) = (\w+)\.serverLevel\(\);""", "ServerLevel $1 = $2.level();",
                    """ServerLevel (\w+) = (\w+)\.level\(\);""", "ServerLevel $1 = $2.serverLevel();")
            // Vanilla entity types are constants of EntityTypes.
            replace("""\bEntityType\.([A-Z][A-Z0-9_]+)\b""", "net.minecraft.world.entity.EntityTypes.$1",
                    """net\.minecraft\.world\.entity\.EntityTypes\.""", "EntityType.")
            // Entity and block entity types are built with their registry key.
            replace("""\.build\(Ripperdoc\.MOD_ID \+ ":([a-z0-9_]+)"\)""",
                    ".build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, Ripperdoc.id(\"$1\")))",
                    """\.build\(net\.minecraft\.resources\.ResourceKey\.create\(net\.minecraft\.core\.registries\.Registries\.ENTITY_TYPE, Ripperdoc\.id\("([a-z0-9_]+)"\)\)\)""",
                    ".build(Ripperdoc.MOD_ID + \":$1\")")
            replace("""BlockEntityType\.Builder\.of\((.*)\)\.build\(null\)\);""", "new BlockEntityType<>($1));",
                    """new BlockEntityType<>\((.*)\)\);""", "BlockEntityType.Builder.of($1).build(null));")
            // Mobs get the server level in their AI step and melee attack.
            replace("""void customServerAiStep\(\)""", "void customServerAiStep(net.minecraft.server.level.ServerLevel serverLevelArg)",
                    """void customServerAiStep\(net.minecraft.server.level.ServerLevel serverLevelArg\)""", "void customServerAiStep()")
            replace("""super\.customServerAiStep\(\)""", "super.customServerAiStep(serverLevelArg)",
                    """super\.customServerAiStep\(serverLevelArg\)""", "super.customServerAiStep()")
            replace("""boolean doHurtTarget\(Entity (\w+)\)""", "boolean doHurtTarget(net.minecraft.server.level.ServerLevel serverLevelArg, Entity $1)",
                    """boolean doHurtTarget\(net.minecraft.server.level.ServerLevel serverLevelArg, Entity (\w+)\)""", "boolean doHurtTarget(Entity $1)")
            replace("""super\.doHurtTarget\((\w+)\)""", "super.doHurtTarget(serverLevelArg, $1)",
                    """super\.doHurtTarget\(serverLevelArg, (\w+)\)""", "super.doHurtTarget($1)")
            // Dropping an item needs the server level.
            replace("""(?<![\w.])spawnAtLocation\(""", "spawnAtLocation((net.minecraft.server.level.ServerLevel) level(), ",
                    """(?<![\w.])spawnAtLocation\(\(net\.minecraft\.server\.level\.ServerLevel\) level\(\), """, "spawnAtLocation(")
            replace("""(\w+)\.spawnAtLocation\(""", "$1.spawnAtLocation((net.minecraft.server.level.ServerLevel) $1.level(), ",
                    """(\w+)\.spawnAtLocation\(\(net\.minecraft\.server\.level\.ServerLevel\) \1\.level\(\), """, "$1.spawnAtLocation(")
            // An entity's scoreboard tags.
            replace("""\bgetTags\(\)\.contains\(""", "entityTags().contains(",
                    """\bentityTags\(\)\.contains\(""", "getTags().contains(")
            // Creating an entity says why it spawns.
            replace("""\.get\(\)\.create\((\w+)\)""", ".get().create($1, net.minecraft.world.entity.EntitySpawnReason.EVENT)",
                    """\.get\(\)\.create\((\w+), net\.minecraft\.world\.entity\.EntitySpawnReason\.EVENT\)""", ".get().create($1)")
            // Boss bars take an id.
            replace("""new ServerBossEvent\(""", "new ServerBossEvent(java.util.UUID.randomUUID(), ",
                    """new ServerBossEvent\(java\.util\.UUID\.randomUUID\(\), """, "new ServerBossEvent(")
            // Game rules live on the server level.
            replace("""(\w+)\.level\(\)\.getGameRules\(\)""", "((net.minecraft.server.level.ServerLevel) $1.level()).getGameRules()",
                    """\(\(net\.minecraft\.server\.level\.ServerLevel\) (\w+)\.level\(\)\)\.getGameRules\(\)""", "$1.level().getGameRules()")
            // A pet's owner is an entity reference.
            replace("""(\w+)\.getOwnerUUID\(\)""", "($1.getOwnerReference() == null ? null : $1.getOwnerReference().getUUID())",
                    """\((\w+)\.getOwnerReference\(\) == null \? null : \1\.getOwnerReference\(\)\.getUUID\(\)\)""", "$1.getOwnerUUID()")
            replace("""(net\.minecraft\.world\.entity\.)?LivingEntity\.getSlotForHand\(([\w.]+(?:\(\))?)\)""", "$2.asEquipmentSlot()",
                    """([\w.]+(?:\(\))?)\.asEquipmentSlot\(\)""", "net.minecraft.world.entity.LivingEntity.getSlotForHand($1)")
            // Dye colors no longer say whether they show in the tooltip.
            replace("""new DyedItemColor\(([^,()]+), true\)""", "new DyedItemColor($1)",
                    """new DyedItemColor\(([^,()]+)\)""", "new DyedItemColor($1, true)")
            // Codec attachments are written as a map.
            replace("""\.serialize\(([\w.]+\.CODEC)\)""", ".serialize($1.fieldOf(\"value\"))",
                    """\.serialize\(([\w.]+\.CODEC)\.fieldOf\("value"\)\)""", ".serialize($1)")
            // Screens draw by extracting render state into a GuiGraphicsExtractor.
            replace("""\bGuiGraphics\b""", "GuiGraphicsExtractor", """\bGuiGraphicsExtractor\b""", "GuiGraphics")
            replace("""public void render\((?=GuiGraphics graphics, int mouseX, int mouseY, float partialTick\))""", "public void extractRenderState(",
                    """public void extractRenderState\((?=GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick\))""", "public void render(")
            replace("""super\.render\(graphics, """, "super.extractRenderState(graphics, ",
                    """super\.extractRenderState\(graphics, """, "super.render(graphics, ")
            // A container screen's background is drawn after the screen's own backdrop.
            replace("""protected void renderBg\(GuiGraphics graphics, float partialTick, int mouseX, int mouseY\) \{""",
                    "public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) { super.extractBackground(graphics, mouseX, mouseY, partialTick);",
                    """public void extractBackground\(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick\) \{ super\.extractBackground\(graphics, mouseX, mouseY, partialTick\);""",
                    "protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {")
            // GuiGraphics calls the extractor doesn't have under the same name go through compat.Gui.
            replace("""\bgraphics\.(drawString|drawCenteredString|renderTooltip|renderItem|renderOutline|blitSprite|blit)\(""",
                    "com.benjaamonti.ripperdoc.compat.Gui.$1(graphics, ",
                    """com\.benjaamonti\.ripperdoc\.compat\.Gui\.(\w+)\(graphics, """, "graphics.$1(")
            // The open screen and the hidden HUD belong to the game's Gui.
            val client = "(mc|minecraft|Minecraft\\.getInstance\\(\\))"
            replace("""\b$client\.screen\b(?!\()""", "$1.gui.screen()", """\b$client\.gui\.screen\(\)""", "$1.screen")
            replace("""\b$client\.setScreen\(""", "$1.gui.setScreen(", """\b$client\.gui\.setScreen\(""", "$1.setScreen(")
            replace("""\b$client\.options\.hideGui\b""", "$1.gui.hud.isHidden()", """\b$client\.gui\.hud\.isHidden\(\)""", "$1.options.hideGui")
            // A swing names its animation; the client no longer tells the server about it.
            replace("""\.swing\(InteractionHand\.(\w+)\)""", ".swing(InteractionHand.$1, net.minecraft.world.item.component.SwingAnimation.DEFAULT, false)",
                    """\.swing\(InteractionHand\.(\w+), net\.minecraft\.world\.item\.component\.SwingAnimation\.DEFAULT, false\)""", ".swing(InteractionHand.$1)")
            // Mouse and key handlers get one event; locals keep the old names for the code inside.
            val mouse = "double mouseX = event.x(), mouseY = event.y(); int button = event.button();"
            val mouseRe = Regex.escape(mouse)
            replace("""public boolean mouseClicked\(double mouseX, double mouseY, int button\) \{""",
                    "public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) { $mouse",
                    """public boolean mouseClicked\(net\.minecraft\.client\.input\.MouseButtonEvent event, boolean doubleClick\) \{ $mouseRe""",
                    "public boolean mouseClicked(double mouseX, double mouseY, int button) {")
            replace("""public boolean mouseReleased\(double mouseX, double mouseY, int button\) \{""",
                    "public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event) { $mouse",
                    """public boolean mouseReleased\(net\.minecraft\.client\.input\.MouseButtonEvent event\) \{ $mouseRe""",
                    "public boolean mouseReleased(double mouseX, double mouseY, int button) {")
            replace("""public boolean mouseDragged\(double mouseX, double mouseY, int button, double dragX, double dragY\) \{""",
                    "public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event, double dragX, double dragY) { $mouse",
                    """public boolean mouseDragged\(net\.minecraft\.client\.input\.MouseButtonEvent event, double dragX, double dragY\) \{ $mouseRe""",
                    "public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {")
            replace("""super\.mouseClicked\(mouseX, mouseY, button\)""", "super.mouseClicked(event, doubleClick)",
                    """super\.mouseClicked\(event, doubleClick\)""", "super.mouseClicked(mouseX, mouseY, button)")
            replace("""super\.mouseReleased\(mouseX, mouseY, button\)""", "super.mouseReleased(event)",
                    """super\.mouseReleased\(event\)""", "super.mouseReleased(mouseX, mouseY, button)")
            replace("""super\.mouseDragged\(mouseX, mouseY, button, dragX, dragY\)""", "super.mouseDragged(event, dragX, dragY)",
                    """super\.mouseDragged\(event, dragX, dragY\)""", "super.mouseDragged(mouseX, mouseY, button, dragX, dragY)")
            val keyLocals = "int keyCode = event.key(), scanCode = event.keycode(), modifiers = event.modifiers();"
            replace("""public boolean (keyPressed|keyReleased)\(int keyCode, int scanCode, int modifiers\) \{""",
                    "public boolean $1(net.minecraft.client.input.KeyEvent event) { $keyLocals",
                    """public boolean (keyPressed|keyReleased)\(net\.minecraft\.client\.input\.KeyEvent event\) \{ ${Regex.escape(keyLocals)}""",
                    "public boolean $1(int keyCode, int scanCode, int modifiers) {")
            replace("""super\.(keyPressed|keyReleased)\(keyCode, scanCode, modifiers\)""", "super.$1(event)",
                    """super\.(keyPressed|keyReleased)\(event\)""", "super.$1(keyCode, scanCode, modifiers)")
            replace("""(\w+)\.matches\(keyCode, scanCode\)""", "$1.matches(event)", """(\w+)\.matches\(event\)""", "$1.matches(keyCode, scanCode)")
        }
    }
}

java.toolchain.languageVersion = JavaLanguageVersion.of(prop("java_version").toInt())

sourceSets.main {
    resources {
        srcDir(rootProject.file("src/generated/resources"))
        exclude("**/*.bbmodel", "**/.cache")
    }
}

// Minecraft 26.3 reads some resources in a newer format. Rather than keep a second copy of them,
// the 26.3 build writes the new files from the ones in src/main/resources, and they take the place
// of the old ones in the jar:
//  - an items/<id>.json for every item model (the trench coat keeps its dye tint),
//  - spawn eggs, which have no shared egg template any more, use the egg of the mob each one is built on,
//  - assets/<mod>/equipment/<material>.json and its texture for the clothes,
//  - crafting and cooking recipes with ingredients written as plain ids and #tags,
//  - mob spawns with one pack "count",
//  - ore features under worldgen/feature,
//  - loot tables and loot modifiers with the newer condition, function and entity predicate fields.
if (mc >= "26.3") {
    val mod = modId
    val sourceRoot = rootProject.file("src/main/resources")
    val modItems = rootProject.file("src/main/java/com/benjaamonti/ripperdoc/registry/ModItems.java")
    val convertedRoot = layout.buildDirectory.dir("generated/resources26_3")
    val convertResources by tasks.registering {
        inputs.dir(sourceRoot)
        inputs.file(modItems)
        outputs.dir(convertedRoot)
        doLast {
            val out = convertedRoot.get().asFile
            out.deleteRecursively()
            val json = groovy.json.JsonSlurper()
            fun write(path: String, value: Any?) {
                val file = File(out, path)
                file.parentFile.mkdirs()
                file.writeText(groovy.json.JsonOutput.prettyPrint(groovy.json.JsonOutput.toJson(value)) + "\n")
            }
            val assets = File(sourceRoot, "assets/$mod")
            val coatColor = Regex("""TRENCH_COAT_COLOR = 0x([0-9A-Fa-f]{6})""").find(modItems.readText())
                ?.groupValues?.get(1)?.toLong(16) ?: error("TRENCH_COAT_COLOR not found in ModItems.java")
            val coatArgb = (0xFF000000L or coatColor).toInt()
            // Mod mob -> the vanilla mob whose spawn egg it borrows.
            val eggs = mapOf(
                "cyberzombie" to "zombie", "cyber_skeleton" to "skeleton", "emp_creeper" to "creeper",
                "elite_piglin_brute" to "piglin_brute", "chromed_warden" to "warden",
                "cyberpsycho" to "vindicator", "ripperdoc" to "villager",
                "cyber_husk" to "husk", "cyber_drowned" to "drowned", "chromed_wither_skeleton" to "wither_skeleton", "biohacker_witch" to "witch", "mantis_vindicator" to "vindicator", "netrunner_evoker" to "evoker", "drone_vex" to "vex",
                "chromed_hoglin" to "hoglin", "chromed_zoglin" to "zoglin", "scrap_piglin" to "piglin", "chromed_zombified_piglin" to "zombified_piglin", "chromed_polar_bear" to "polar_bear", "iridium_golem" to "iron_golem",
            )
            File(assets, "models/item").listFiles { f -> f.name.endsWith(".json") }!!.forEach { model ->
                val id = model.nameWithoutExtension
                val egg = id.removeSuffix("_spawn_egg").takeIf { id.endsWith("_spawn_egg") }
                val itemModel: Map<String, Any> = when {
                    egg != null -> mapOf("type" to "minecraft:model",
                        "model" to "minecraft:item/${eggs[egg] ?: error("No vanilla egg chosen for $id")}_spawn_egg")
                    id == "trench_coat" -> mapOf("type" to "minecraft:model", "model" to "$mod:item/$id",
                        "tints" to listOf(mapOf("type" to "minecraft:dye", "default" to coatArgb)))
                    else -> mapOf("type" to "minecraft:model", "model" to "$mod:item/$id")
                }
                write("assets/$mod/items/$id.json", mapOf("model" to itemModel))
                // The old egg models point at a template that's gone; leave them out.
                if (egg != null) write("assets/$mod/models/item/$id.json", mapOf("parent" to "minecraft:item/generated",
                    "textures" to mapOf("layer0" to "minecraft:item/${eggs[egg]}_spawn_egg")))
            }
            File(assets, "textures/models/armor").listFiles { f -> f.name.endsWith("_layer_1.png") }!!.forEach { texture ->
                val name = texture.name.removeSuffix("_layer_1.png")
                val layer = if (name == "trench_coat") mapOf("texture" to "$mod:$name",
                    "dyeable" to mapOf("color_when_undyed" to coatArgb)) else mapOf("texture" to "$mod:$name")
                write("assets/$mod/equipment/$name.json", mapOf("layers" to mapOf("humanoid" to listOf(layer))))
                texture.copyTo(File(out, "assets/$mod/textures/entity/equipment/humanoid/$name.png"), true)
            }
            fun ingredient(value: Any?): Any? = when (value) {
                is Map<*, *> -> value["item"] ?: value["tag"]?.let { "#$it" } ?: value
                is List<*> -> value.map { ingredient(it) }
                else -> value
            }
            File(sourceRoot, "data/$mod/recipe").walkTopDown().filter { it.isFile && it.name.endsWith(".json") }.forEach { file ->
                @Suppress("UNCHECKED_CAST")
                val recipe = (json.parse(file) as Map<String, Any?>).toMutableMap()
                if (recipe["type"] == "$mod:engineering") return@forEach
                (recipe["key"] as? Map<*, *>)?.let { key -> recipe["key"] = key.mapValues { ingredient(it.value) } }
                recipe["ingredients"]?.let { recipe["ingredients"] = ingredient(it) }
                recipe["ingredient"]?.let { recipe["ingredient"] = ingredient(it) }
                write(file.relativeTo(sourceRoot).invariantSeparatorsPath, recipe)
            }
            // Mob spawns give the pack size as one "count" instead of minCount and maxCount.
            fun spawner(value: Any?): Any? = when (value) {
                is List<*> -> value.map { spawner(it) }
                is Map<*, *> -> {
                    val min = value["minCount"] as Int
                    val max = value["maxCount"] as Int
                    value.filterKeys { it != "minCount" && it != "maxCount" } + ("count" to if (min == max) min
                        else mapOf("type" to "minecraft:uniform", "min_inclusive" to min, "max_inclusive" to max))
                }
                else -> value
            }
            File(sourceRoot, "data/$mod/neoforge/biome_modifier").listFiles { f -> f.name.endsWith(".json") }!!.forEach { file ->
                @Suppress("UNCHECKED_CAST")
                val modifier = json.parse(file) as Map<String, Any?>
                if (modifier["type"] != "neoforge:add_spawns") return@forEach
                write(file.relativeTo(sourceRoot).invariantSeparatorsPath, modifier + ("spawners" to spawner(modifier["spawners"])))
            }
            // Configured features moved to worldgen/feature, with the config inline and block states as plain ids.
            fun state(value: Any?): Any? = when (value) {
                is Map<*, *> -> if (value.keys == setOf("Name")) value["Name"] else value.mapValues { state(it.value) }
                is List<*> -> value.map { state(it) }
                else -> value
            }
            File(sourceRoot, "data/$mod/worldgen/configured_feature").listFiles { f -> f.name.endsWith(".json") }!!.forEach { file ->
                @Suppress("UNCHECKED_CAST")
                val feature = json.parse(file) as Map<String, Any?>
                @Suppress("UNCHECKED_CAST")
                val config = state(feature["config"]) as Map<String, Any?>
                write("data/$mod/worldgen/feature/${file.name}", mapOf("type" to feature["type"]) + config)
            }
            // Loot conditions and functions name their kind with "type", and each loot entry, pool or
            // function takes one "condition" (several go in an all_of) and one "modifier" (a list is fine).
            lateinit var loot: (Any?) -> Any?
            fun typed(value: Any?, key: String): Any? = (value as? Map<*, *>)
                ?.let { node -> loot(node.mapKeys { if (it.key == key) "type" else it.key }) } ?: loot(value)
            loot = { value ->
                when (value) {
                    is List<*> -> value.map { loot(it) }
                    is Map<*, *> -> buildMap {
                        value.forEach { (key, child) ->
                            when (key) {
                                "conditions" -> {
                                    val terms = (child as List<*>).map { typed(it, "condition") }
                                    put("condition", terms.singleOrNull() ?: mapOf("type" to "minecraft:all_of", "terms" to terms))
                                }
                                "terms" -> put("terms", (child as List<*>).map { typed(it, "condition") })
                                "term" -> put("term", typed(child, "condition"))
                                // An entity predicate names its entity type under its own key now.
                                "predicate" -> put("predicate", (child as? Map<*, *>)
                                    ?.mapKeys { if (it.key == "type") "minecraft:entity_type" else it.key }
                                    ?.let { loot(it) } ?: loot(child))
                                "functions" -> {
                                    val functions = (child as List<*>).map { typed(it, "function") }
                                    put("modifier", functions.singleOrNull() ?: functions)
                                }
                                else -> put(key as String, loot(child))
                            }
                        }
                    }
                    else -> value
                }
            }
            File(sourceRoot, "data").walkTopDown()
                .filter { it.isFile && it.name.endsWith(".json") }
                .filter { it.invariantSeparatorsPath.contains("/loot_table/") || it.invariantSeparatorsPath.contains("/loot_modifiers/") }
                .forEach { file -> write(file.relativeTo(sourceRoot).invariantSeparatorsPath, loot(json.parse(file))) }
        }
    }
    sourceSets.main { resources.srcDir(convertResources) }
    // A converted file replaces the old one of the same name.
    tasks.processResources {
        val converted = convertedRoot.get().asFile
        duplicatesStrategy = DuplicatesStrategy.INCLUDE
        eachFile { if (!file.startsWith(converted) && File(converted, path).exists()) exclude() }
        exclude("data/*/worldgen/configured_feature/**")
        // Every file in loot_modifiers is a modifier now, so the old list of them would fail to load.
        exclude("data/neoforge/loot_modifiers/global_loot_modifiers.json")
    }
}

// Game tests and their structures run in the development runs but stay out of the published jar.
val gametest: SourceSet by sourceSets.creating {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}

// On 1.21.1 a test's block positions count from the layer under its structure, and on 26.3 from the
// structure's own first layer, under a barrier ceiling. The test structures are empty air, so making
// them one block taller on 26.3 puts every position the tests use back where it was on 1.21.1.
if (mc >= "26.3") {
    tasks.named<ProcessResources>(gametest.processResourcesTaskName) {
        doLast {
            val sizeTag = byteArrayOf(9, 0, 4, 's'.code.toByte(), 'i'.code.toByte(), 'z'.code.toByte(), 'e'.code.toByte(), 3, 0, 0, 0, 3)
            destinationDir.walkTopDown().filter { it.isFile && it.extension == "nbt" && it.parentFile.name == "structure" }.forEach { file ->
                val bytes = GZIPInputStream(file.inputStream()).use { it.readBytes() }
                val at = (0..bytes.size - sizeTag.size).firstOrNull { i -> sizeTag.indices.all { bytes[i + it] == sizeTag[it] } }
                    ?: error("No size in ${file.name}")
                val buffer = ByteBuffer.wrap(bytes)
                val y = at + sizeTag.size + 4
                buffer.putInt(y, buffer.getInt(y) + 1)
                GZIPOutputStream(file.outputStream()).use { it.write(bytes) }
            }
        }
    }
}

neoForge {
    version = prop("neo_version")
    addModdingDependenciesTo(gametest)

    runs {
        register("client") {
            client()
            systemProperty("neoforge.enabledGameTestNamespaces", modId)
        }
        register("server") {
            server()
            programArgument("--nogui")
            systemProperty("neoforge.enabledGameTestNamespaces", modId)
        }
        register("gameTestServer") {
            type = "gameTestServer"
            systemProperty("neoforge.enabledGameTestNamespaces", modId)
        }
        register("data") {
            data()
            programArguments.addAll(
                "--mod", modId, "--all",
                "--output", rootProject.file("src/generated/resources/").absolutePath,
                "--existing", rootProject.file("src/main/resources/").absolutePath,
            )
        }
        configureEach {
            // One game folder per Minecraft version, so worlds and configs don't mix.
            gameDirectory = rootProject.file("run/${project.name}")
            sourceSet = gametest
            systemProperty("forge.logging.markers", "REGISTRIES")
            logLevel = org.slf4j.event.Level.DEBUG
        }
    }

    mods {
        register(modId) {
            sourceSet(sourceSets.main.get())
            sourceSet(gametest)
        }
    }
}

// Mods that run in the development runs but are never a dependency of the published jar.
val localRuntime: Configuration by configurations.creating
configurations.runtimeClasspath { extendsFrom(localRuntime) }
configurations.named(gametest.runtimeClasspathConfigurationName) { extendsFrom(localRuntime) }
configurations.named(gametest.compileClasspathConfigurationName) { extendsFrom(configurations.compileClasspath.get()) }

repositories {
    mavenCentral()
    // JEI, only for the optional recipe viewer plugin.
    exclusiveContent {
        forRepository { maven("https://maven.blamejared.com") }
        filter { includeGroup("mezz.jei"); includeGroup("net.mezzdev.config") }
    }
}

dependencies {
    // Optional: compiled against JEI's API, never bundled. The plugin only loads when JEI is installed.
    compileOnly("mezz.jei:jei-${prop("minecraft_version")}-neoforge-api:${prop("jei_version")}")
    // JEI in the development runs only, to check the plugin.
    localRuntime("mezz.jei:jei-${prop("minecraft_version")}-neoforge:${prop("jei_version")}")
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

val generateModMetadata by tasks.registering(ProcessResources::class) {
    val replaceProperties = listOf(
        "minecraft_version", "minecraft_version_range", "neo_version", "loader_version_range", "jei_version_range",
        "mod_id", "mod_name", "mod_license", "mod_version", "mod_authors", "mod_credits", "mod_description",
    ).associateWith { prop(it) } +
        // The loader on 26.3 calls the logo in the info panel a banner and warns at every start about the old name.
        mapOf("logo_key" to if (mc >= "26.3") "bannerFile" else "logoFile")
    inputs.properties(replaceProperties)
    expand(replaceProperties)
    from(rootProject.file("src/main/templates"))
    into(layout.buildDirectory.dir("generated/sources/modMetadata"))
}
sourceSets.main { resources.srcDir(generateModMetadata) }
neoForge.ideSyncTask(generateModMetadata)

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

tasks.named<Jar>("jar") {
    val licenseName = "LICENSE_$modId"
    from(rootProject.file("LICENSE")) { rename { licenseName } }
}

idea {
    module {
        isDownloadSources = true
        isDownloadJavadoc = true
    }
}
