# BridgeLib

Library mod for Minecraft 1.20.1 (Forge 47.3.0+, Java 17). It gives mod developers one API for:

- JEI and EMI: hiding items and adding info pages
- Jade: block and entity tooltips, progress bars, server-synced block data
- Curios: equipped checks and tick/equip/unequip hooks
- Create and Farmer's Delight: recipe injection and recipe builders, without depending on either mod
- Optimization mods (Embeddium, Oculus, ModernFix, FerriteCore, Entity Culling, ImmediatelyFast): detection, versions, render compatibility helpers, client hooks, visual effects

Every integration is isolated. If the target mod is not installed, its classes are never loaded.

- Mod id: `bridgelib`
- Package: `com.bridgelib`
- License: MIT
- Current version: 1.1.0

## Contents

1. [Version history](#version-history)
2. [Requirements](#requirements)
3. [Installation](#installation)
4. [Project layout](#project-layout)
5. [How isolation works](#how-isolation-works)
6. [Timing: when to call what](#timing-when-to-call-what)
7. [JEI](#jei)
8. [EMI](#emi)
9. [Jade](#jade)
10. [Curios](#curios)
11. [Recipes](#recipes)
12. [Optimization API](#optimization-api)
13. [Client API](#client-api)
14. [Internal classes](#internal-classes)
15. [Building](#building)
16. [Limitations](#limitations)
17. [Troubleshooting](#troubleshooting)
18. [Verification status](#verification-status)
19. [License](#license)

## Version history

### 1.1.0

- Optimization API: `BridgeOptimization`, `OptimizationMod`, `Capability`, `IntegrationInfo`, `IntegrationBuilder`, `ModVersion`, `OptimizationIntegration`.
- Integrations for Embeddium, Oculus, ModernFix, FerriteCore, Entity Culling, ImmediatelyFast. No compile-time dependencies.
- Render policies for blocks, block entities and entities: `BridgeRenderPolicy`, `RenderPolicy`.
- Client API in `com.bridgelib.api.client`: `BridgeRenderCompat`, `BridgeClientHooks`, `BridgeVisualEffects`, `VisualEffect`, `EffectContext`, `HookOptions`, `HookHandle`, `RenderFrameState`, `EffectQuality`.
- Optional dependencies for the six optimization mods added to `mods.toml`.
- All 1.0.5 and 1.0.0 APIs are unchanged.

### 1.0.5

- `CreateRecipeBuilder` (sequenced assembly, mixing) and `FarmerRecipeBuilder` (cooking pot, cutting board).
- Jade: `addBlockProgressBar`, `addServerBlockData`.
- Curios: `onCurioTick`, `onCurioEquip`, `onCurioUnequip`.
- `ToFloatFunction` functional interface.

### 1.0.0

- JEI: `BridgeJEI` (`hideItem`, `hideItems`, `addInfo`).
- EMI: `BridgeEMI` (`hideItem`, `hideItems`, `addInfo`).
- Jade: `BridgeJade` (`addBlockTooltip`, `addEntityTooltip`).
- Curios: `BridgeCurios.isEquipped`.
- Dynamic recipes: `DynamicRecipeInjector` and `BridgeRecipes` (cutting, cooking pot, milling, crushing, pressing, raw recipes).

## Requirements

| Item | Value |
|---|---|
| Minecraft | 1.20.1 |
| Forge | 47.3.0 or newer |
| Java | 17 |
| Mandatory mod dependencies | none besides Forge and Minecraft |

Optional mods BridgeLib integrates with (declared as optional in `mods.toml`): JEI 15+, EMI 1.1+, Jade 11+, Curios 5+, Embeddium, Oculus, ModernFix, FerriteCore, Entity Culling, ImmediatelyFast. Create and Farmer's Delight are not declared; recipes for them are guarded by a mod-loaded condition.

## Installation

`build.gradle` of your mod:

```groovy
repositories {
    maven {
        url "https://cursemaven.com"
        content {
            includeGroup "curse.maven"
        }
    }
    exclusiveContent {
        forRepository {
            maven { url = 'https://modrinth.com' }
        }
        filter {
            includeGroup 'maven.modrinth'
        }
    }
}

dependencies {
    // CurseForge (replace <PROJECT_ID> and <FILE_ID> from the CurseForge file page)
    implementation fg.deobf("curse.maven:bridgelib-<PROJECT_ID>:<FILE_ID>")

    // Or Modrinth (once approved)
    // implementation fg.deobf("maven.modrinth:bridgelib:1.1.0")
}
```


`mods.toml` of your mod:

```toml
[[dependencies.yourmodid]]
modId="bridgelib"
mandatory=true
versionRange="[1.1.0,)"
ordering="AFTER"
side="BOTH"
```

Use `versionRange="[1.0.0,)"` if you only use 1.0.0 APIs and want to stay compatible with older installs.

## Project layout

| Package | Content |
|---|---|
| `com.bridgelib` | `BridgeLib` main class, `MOD_ID`, `LOGGER`, `isLoaded(String)`, `id(String)` |
| `com.bridgelib.api` | `BridgeJEI`, `BridgeEMI`, `BridgeJade`, `BridgeCurios`, `BridgeRecipes` |
| `com.bridgelib.api.builders` | `CreateRecipeBuilder`, `FarmerRecipeBuilder` |
| `com.bridgelib.api.function` | `ToFloatFunction` |
| `com.bridgelib.api.optimization` | Optimization API (common, safe on servers) |
| `com.bridgelib.api.client` | Client-only API |
| `com.bridgelib.compat.jei` / `emi` / `jade` / `curios` | Isolated integration classes, not part of the API |
| `com.bridgelib.compat.optimization` | Isolated optimization mod integrations |
| `com.bridgelib.core` | Internals: `DynamicRecipeInjector`, `RecipeJson`, `CuriosHooks` |
| `com.bridgelib.core.optimization` | Internals: `IntegrationManager`, base classes, `RenderState` |
| `com.bridgelib.core.optimization.client` | Internals: `RenderDispatcher`, `ClientBootstrap` |

Only `com.bridgelib.api.*` is public API. Everything in `compat` and `core` can change between versions.

## How isolation works

- JEI, EMI and Jade plugin classes (`BridgeJeiPlugin`, `BridgeEmiPlugin`, `BridgeJadePlugin`) are discovered and loaded by those mods through their own annotations. Without the mod, the class is never loaded.
- `BridgeCuriosCompat` is only touched after `BridgeLib.isLoaded("curios")` is true. A `LinkageError` is caught and disables Curios features.
- Embeddium, ModernFix and FerriteCore integrations only check the mod list.
- Oculus, Entity Culling and ImmediatelyFast are accessed through reflection with cached `Method` objects. A missing class or method gives a neutral result (`false`), never an exception. After the first failed call the integration disables itself and logs once.
- All public API classes in `com.bridgelib.api` (except `api.client`) contain no references to other mods or to client classes, so they are safe to load on a dedicated server.
- `api.client` classes are annotated `@OnlyIn(Dist.CLIENT)`. Do not reference them from code that runs on a dedicated server.

## Timing: when to call what

Call registration methods in your mod constructor or in `FMLCommonSetupEvent`.

| API | Deadline |
|---|---|
| `BridgeJEI.addInfo` | before JEI registers recipes (client load) |
| `BridgeJEI.hideItem(s)` | any time; applied immediately if the JEI runtime is available, otherwise when it becomes available |
| `BridgeEMI.hideItem(s)`, `addInfo` | before EMI builds its index; later changes apply on the next EMI reload |
| `BridgeJade.*` | any time; server data providers must be registered on both sides |
| `BridgeCurios.on*` | any time |
| `BridgeRecipes.*`, recipe builders | before data packs load; later registrations are picked up the next time data packs are loaded |
| `BridgeOptimization.register` | any time; detection runs immediately if BridgeLib is already past common setup |
| `BridgeRenderPolicy.*` | any time |
| `BridgeClientHooks`, `BridgeVisualEffects` | any time on the client |

## JEI

Class: `com.bridgelib.api.BridgeJEI`. Since 1.0.0.

| Method | Description |
|---|---|
| `static void hideItem(Item item)` | Hide one item from the JEI ingredient list |
| `static void hideItems(Collection<Item> items)` | Hide several items |
| `static void addInfo(Item item, Component... lines)` | Add an info page for an item. Every call adds one page |
| `static boolean isHidden(Item item)` | Whether the item was hidden through BridgeJEI |
| `static Set<Item> snapshotHidden()` | Copy of the hidden set |
| `static Map<Item, List<List<Component>>> snapshotInfo()` | Copy of all info pages |

`Items.AIR` is ignored. `null` arguments throw `NullPointerException`. Hiding is done on the client thread through `IIngredientManager.removeIngredientsAtRuntime`.

```java
BridgeJEI.hideItem(Items.BARRIER);
BridgeJEI.hideItems(List.of(Items.DEBUG_STICK, Items.STRUCTURE_VOID));
BridgeJEI.addInfo(Items.DIAMOND, Component.literal("Found deep underground."));
```

`bindRuntime` and `unbindRuntime` are used by the JEI plugin and should not be called from other code.

## EMI

Class: `com.bridgelib.api.BridgeEMI`. Since 1.0.0. Same methods as `BridgeJEI` except for the runtime binding.

| Method | Description |
|---|---|
| `static void hideItem(Item item)` | Hide one item |
| `static void hideItems(Collection<Item> items)` | Hide several items |
| `static void addInfo(Item item, Component... lines)` | Add an info recipe for an item |
| `static boolean isHidden(Item item)` | Hidden check |
| `static Set<Item> snapshotHidden()` | Copy of the hidden set |
| `static Map<Item, List<List<Component>>> snapshotInfo()` | Copy of all info pages |

The data is applied by `BridgeEmiPlugin` while EMI registers plugins (`removeEmiStacks`, `EmiInfoRecipe`). Changes after EMI has loaded take effect on the next EMI reload. Info recipe ids have the form `bridgelib:info/<namespace>/<path>/<index>`.

```java
BridgeEMI.hideItem(Items.BARRIER);
BridgeEMI.addInfo(Items.DIAMOND, Component.literal("Found deep underground."));
```

## Jade

Class: `com.bridgelib.api.BridgeJade`.

| Method | Since | Description |
|---|---|---|
| `addBlockTooltip(Block, Function<BlockState, Component>)` | 1.0.0 | Add a tooltip line for a block |
| `addEntityTooltip(EntityType<?>, Function<Entity, Component>)` | 1.0.0 | Add a tooltip line for an entity type |
| `addBlockProgressBar(Block, ToFloatFunction<BlockState>, Component label, int color)` | 1.0.5 | Add a progress bar |
| `addServerBlockData(Block, BiConsumer<CompoundTag, BlockEntity> writer, BiConsumer<CompoundTag, List<Component>> reader)` | 1.0.5 | Sync data from the server and render lines on the client |

Behavior:

- Tooltip functions returning `null` add nothing. A function that throws is removed and logged.
- Progress bar value is read from the client-side `BlockState` and clamped to 0..1. `NaN` becomes 0. `color` is an ARGB int, for example `0xFF55CC55`.
- Server data: `writer` runs on the server with the block entity and fills a `CompoundTag`. `reader` runs on the client with that tag and appends lines. An empty tag is not sent.
- Each registered entry gets its own sub-tag under the key `bridgelib_server` (`e0`, `e1`, ...). Entries are matched by registration order, so register them in the same order on both sides.
- A bar or server data entry that throws is disabled and logged once.
- `ToFloatFunction` is `com.bridgelib.api.function.ToFloatFunction<T>` with one method, `float apply(T value)`. It is not the vanilla interface of the same name.

```java
BridgeJade.addBlockTooltip(Blocks.FURNACE, state ->
        Component.literal("Lit: " + state.getValue(BlockStateProperties.LIT)));

BridgeJade.addEntityTooltip(EntityType.VILLAGER, entity ->
        Component.literal("Villager"));

BridgeJade.addBlockProgressBar(MyBlocks.MACHINE.get(),
        state -> state.getValue(MachineBlock.PROGRESS) / 4.0F,
        Component.literal("Progress"), 0xFF55CC55);

BridgeJade.addServerBlockData(MyBlocks.MACHINE.get(),
        (tag, blockEntity) -> {
            if (blockEntity instanceof MachineBlockEntity machine) {
                tag.putInt("energy", machine.getEnergy());
            }
        },
        (tag, lines) -> lines.add(Component.literal("Energy: " + tag.getInt("energy") + " FE")));
```

The other public methods (`collectBlockTooltips`, `collectEntityTooltips`, `collectBlockBars`, `writeServerData`, `readServerData`) are used by the Jade plugin.

## Curios

Class: `com.bridgelib.api.BridgeCurios`.

| Method | Since | Description |
|---|---|---|
| `static boolean isAvailable()` | 1.0.0 | Whether Curios is loaded |
| `static boolean isEquipped(LivingEntity, Item)` | 1.0.0 | Whether the entity wears the item in any curio slot. Returns `false` without Curios |
| `static void onCurioTick(Item, BiConsumer<LivingEntity, ItemStack>)` | 1.0.5 | Called every tick while the item is worn |
| `static void onCurioEquip(Item, BiConsumer<LivingEntity, ItemStack>)` | 1.0.5 | Called when the item appears in a curio slot |
| `static void onCurioUnequip(Item, BiConsumer<LivingEntity, ItemStack>)` | 1.0.5 | Called when the item leaves a curio slot |
| `static void init()` | 1.0.5 | Internal; called by `BridgeLib` |

Behavior:

- All methods are safe to call without Curios. Handlers simply never fire.
- Tick handlers run on `LivingTickEvent` for every living entity that has a Curios inventory, on both logical sides. Check `entity.level().isClientSide` in your handler if needed. The listener does nothing while no tick handler is registered.
- Equip and unequip use Curios' `CurioChangeEvent`. A change where only the NBT of the same item differs is ignored. Items already worn when an entity loads can trigger an equip call.
- A handler that throws is removed and logged.

```java
boolean wearing = BridgeCurios.isEquipped(player, Items.TOTEM_OF_UNDYING);

BridgeCurios.onCurioTick(MyItems.RING.get(), (entity, stack) -> entity.clearFire());
BridgeCurios.onCurioEquip(MyItems.RING.get(), (entity, stack) -> { });
BridgeCurios.onCurioUnequip(MyItems.RING.get(), (entity, stack) -> { });
```

## Recipes

Recipes are generated as JSON and served from an in-memory data pack named `bridgelib_dynamic_recipes`. Because they are normal data pack recipes, KubeJS and CraftTweaker see them like any other recipe.

Every generated recipe contains a `forge:mod_loaded` condition for the target mod (`create` or `farmersdelight`). If the mod is missing, the recipe is skipped by Forge.

JSON is built lazily when the pack is read, not when you register.

### Simple API (1.0.0): `BridgeRecipes`

| Method | Target |
|---|---|
| `addCuttingRecipe(ResourceLocation id, Ingredient input, ItemStack output, int count)` | Farmer's Delight cutting, tool tag `forge:tools/knives` |
| `addCuttingRecipe(ResourceLocation id, Ingredient input, Ingredient tool, ItemStack output, int count)` | Farmer's Delight cutting, custom tool |
| `addCookingPotRecipe(ResourceLocation id, List<Ingredient> inputs, ItemStack output, float xp, int cookTime)` | Farmer's Delight cooking pot |
| `addCookingPotRecipe(ResourceLocation id, List<Ingredient> inputs, ItemStack output, ItemStack container, float xp, int cookTime)` | Same, with container |
| `addMillingRecipe(ResourceLocation id, Ingredient input, ItemStack output, int duration)` | Create milling |
| `addCrushingRecipe(ResourceLocation id, Ingredient input, ItemStack output, int duration)` | Create crushing |
| `addPressingRecipe(ResourceLocation id, Ingredient input, ItemStack output)` | Create pressing |
| `addRawRecipe(ResourceLocation id, JsonObject json)` | Any recipe JSON |
| `removeRecipe(ResourceLocation id)` | Unregister a recipe added by BridgeLib |

Rules: ingredients and outputs must not be empty; cooking pot accepts 1 to 6 inputs; `cookTime` and `duration` are raised to at least 1; negative `xp` becomes 0. Violations throw `IllegalArgumentException` at the call.

```java
BridgeRecipes.addCuttingRecipe(id, Ingredient.of(Items.PUMPKIN), new ItemStack(Items.PUMPKIN_SEEDS), 4);
BridgeRecipes.addCookingPotRecipe(id, List.of(Ingredient.of(Items.CARROT)), new ItemStack(Items.RABBIT_STEW), 1.0F, 200);
BridgeRecipes.addMillingRecipe(id, Ingredient.of(Items.WHEAT), new ItemStack(Items.BONE_MEAL), 100);
BridgeRecipes.addCrushingRecipe(id, Ingredient.of(Items.COBBLESTONE), new ItemStack(Items.GRAVEL), 250);
BridgeRecipes.addPressingRecipe(id, Ingredient.of(Items.IRON_INGOT), new ItemStack(Items.IRON_NUGGET, 9));
```

### Builders (1.0.5)

All builders end with `register()`, which validates the recipe, snapshots the values and returns the recipe id. Missing required parts throw `IllegalStateException`; invalid values throw `IllegalArgumentException`. Chances must be in the range (0, 1].

#### `CreateRecipeBuilder.mixing(id)`

| Method | Description |
|---|---|
| `input(Ingredient)` / `input(Ingredient, int amount)` | Item input; `amount` repeats the ingredient |
| `fluidInput(FluidStack)` | Fluid input |
| `output(ItemStack)` / `output(ItemStack, float chance)` | Item output |
| `fluidOutput(FluidStack)` | Fluid output |
| `heat(CreateRecipeBuilder.HeatCondition)` | `NONE`, `HEATED`, `SUPERHEATED`. `NONE` is not written |
| `duration(int ticks)` | Processing time |

Limits: up to 64 item inputs, 4 item outputs, 2 fluid inputs, 2 fluid outputs. At least one input and one output are required.

```java
CreateRecipeBuilder.mixing(new ResourceLocation("yourmod", "syrup"))
        .input(Ingredient.of(Items.SUGAR), 2)
        .fluidInput(new FluidStack(Fluids.WATER, 500))
        .fluidOutput(new FluidStack(MyFluids.SYRUP.get(), 250))
        .heat(CreateRecipeBuilder.HeatCondition.HEATED)
        .duration(100)
        .register();
```

#### `CreateRecipeBuilder.sequencedAssembly(id)`

| Method | Description |
|---|---|
| `input(Ingredient)` | Starting item |
| `transitionalItem(Item)` / `transitionalItem(ItemStack)` | Transitional item |
| `loops(int)` | Number of repeats, at least 1. Default 1 |
| `addPressing()` | Pressing step |
| `addCutting()` / `addCutting(int processingTime)` | Cutting step |
| `addDeploying(Ingredient held)` / `addDeploying(Ingredient held, boolean keepHeldItem)` | Deploying step |
| `addFilling(FluidStack)` | Filling step |
| `result(ItemStack)` / `result(ItemStack, float chance)` | Possible result. Chances act as relative weights in Create |

Required: input, transitional item, at least one step, at least one result (maximum 16).

```java
CreateRecipeBuilder.sequencedAssembly(new ResourceLocation("yourmod", "precision_gear"))
        .input(Ingredient.of(Items.IRON_INGOT))
        .transitionalItem(MyItems.INCOMPLETE_GEAR.get())
        .loops(3)
        .addDeploying(Ingredient.of(Items.GOLD_NUGGET))
        .addPressing()
        .addFilling(new FluidStack(Fluids.WATER, 250))
        .addCutting()
        .result(new ItemStack(MyItems.GEAR.get()), 0.8F)
        .result(new ItemStack(Items.IRON_NUGGET), 0.2F)
        .register();
```

#### `FarmerRecipeBuilder.cookingPot(id)`

| Method | Description |
|---|---|
| `ingredient(Ingredient)` / `ingredients(List<Ingredient>)` | Inputs, 1 to 6 |
| `result(ItemStack)` | Result |
| `container(ItemStack)` | Container item (for example a bowl); only the item is used |
| `cookTime(int ticks)` | Default 200 |
| `experience(float)` | Default 0 |
| `tab(FarmerRecipeBuilder.RecipeBookTab)` | `MEALS`, `DRINKS`, `MISC`. Not written if unset |
| `group(String)` | Recipe group |

```java
FarmerRecipeBuilder.cookingPot(new ResourceLocation("yourmod", "veggie_stew"))
        .ingredient(Ingredient.of(Items.CARROT))
        .ingredient(Ingredient.of(Items.POTATO))
        .result(new ItemStack(Items.RABBIT_STEW))
        .container(new ItemStack(Items.BOWL))
        .cookTime(200)
        .experience(1.0F)
        .tab(FarmerRecipeBuilder.RecipeBookTab.MEALS)
        .register();
```

#### `FarmerRecipeBuilder.cuttingBoard(id)`

| Method | Description |
|---|---|
| `input(Ingredient)` | Input |
| `tool(Ingredient)` | Tool as an ingredient |
| `toolTag(ResourceLocation)` | Tool as an item tag |
| `toolAction(String)` | Tool action, for example `axe_strip` |
| `result(ItemStack)` / `result(ItemStack, float chance)` | Output, 1 to 4 results |
| `sound(ResourceLocation)` | Sound id |
| `group(String)` | Recipe group |

Several `tool*` calls are combined into one array. Without any tool call, the tag `forge:tools/knives` is used.

```java
FarmerRecipeBuilder.cuttingBoard(new ResourceLocation("yourmod", "log_stripping"))
        .input(Ingredient.of(Items.OAK_LOG))
        .toolAction("axe_strip")
        .toolTag(new ResourceLocation("minecraft", "axes"))
        .result(new ItemStack(Items.STRIPPED_OAK_LOG))
        .result(new ItemStack(MyItems.BARK.get()), 0.25F)
        .sound(new ResourceLocation("minecraft", "item.axe.strip"))
        .register();
```

### Generated JSON

| Recipe | Type | Main fields |
|---|---|---|
| Cutting | `farmersdelight:cutting` | `ingredients` (1), `tool`, `result` (array, optional `chance`), `sound` |
| Cooking pot | `farmersdelight:cooking` | `ingredients`, `result`, `container`, `experience`, `cookingtime`, `recipe_book_tab`, `group` |
| Milling | `create:milling` | `ingredients`, `results`, `processingTime` |
| Crushing | `create:crushing` | `ingredients`, `results`, `processingTime` |
| Pressing | `create:pressing` | `ingredients`, `results` |
| Mixing | `create:mixing` | `heatRequirement`, `ingredients` (items and fluids), `results` (items and fluids), `processingTime` |
| Sequenced assembly | `create:sequenced_assembly` | `ingredient`, `transitionalItem`, `sequence`, `results`, `loops` |

Stacks are written as `item`, `count` (only when above 1), `nbt` (as a string, only when present), `chance` (only when below 1). Fluids are written as `fluid`, `amount`, `nbt`.

These formats target the Create 0.5.x and Farmer's Delight 1.2.x series on 1.20.1. Other versions of those mods may use different schemas.

## Optimization API

Package: `com.bridgelib.api.optimization`. Common code, safe on servers.

### Supported mods

| `OptimizationMod` | Mod id | Declared capabilities | Provided |
|---|---|---|---|
| `EMBEDDIUM` | `embeddium` | `CHUNK_RENDERING` | detection, version |
| `OCULUS` | `oculus` | `SHADERS` | shader pack state, shadow pass state |
| `MODERNFIX` | `modernfix` | `MEMORY_OPTIMIZATION`, `STARTUP_OPTIMIZATION`, `DYNAMIC_RESOURCES` | detection, version |
| `FERRITECORE` | `ferritecore` | `MEMORY_OPTIMIZATION` | detection, version |
| `ENTITY_CULLING` | `entityculling` | `ENTITY_CULLING` | enabled state, render bypass, cull state queries |
| `IMMEDIATELYFAST` | `immediatelyfast` | `BATCHED_RENDERING` | HUD batching, config reads |

Extra capabilities added at runtime when the mod's API could be linked:

- Oculus: `SHADOW_PASS_DETECTION`, `RUNTIME_API`
- Entity Culling: `RUNTIME_API` (if cull state or render bypass is available)
- ImmediatelyFast: `RUNTIME_API`

Capabilities that exist: `CHUNK_RENDERING`, `SHADERS`, `SHADOW_PASS_DETECTION`, `ENTITY_CULLING`, `BATCHED_RENDERING`, `MEMORY_OPTIMIZATION`, `STARTUP_OPTIMIZATION`, `DYNAMIC_RESOURCES`, `RUNTIME_API`.

Mod-side API classes that BridgeLib looks for:

| Mod | Classes probed |
|---|---|
| Oculus | `net.irisshaders.iris.api.v0.IrisApi`, `net.coderbot.iris.api.v0.IrisApi` |
| Entity Culling | `dev.tr7zw.entityculling.versionless.api.EntityCullingAPIVersionless`, `dev.tr7zw.entityculling.access.Cullable` |
| ImmediatelyFast | `net.raphimc.immediatelyfastapi.ImmediatelyFastApi`, `ApiAccess`, `BatchingAccess`, `ConfigAccess` |

### `BridgeOptimization`

| Method | Description |
|---|---|
| `isPresent(OptimizationMod)` / `isPresent(String id)` | Whether the integration's mod is loaded |
| `get(OptimizationMod)` / `get(String id)` | `Optional<OptimizationIntegration>` |
| `integrations()` | All registered integrations |
| `snapshot()` | `List<IntegrationInfo>` for all integrations |
| `withCapability(Capability)` | Infos of present integrations with that capability |
| `hasCapability(Capability)` | Whether any present integration has it |
| `version(OptimizationMod)` | `Optional<String>` of the installed version |
| `isVersionAtLeast(OptimizationMod, String)` | Version comparison; `false` if not installed |
| `register(OptimizationIntegration)` | Register a custom integration |
| `integration(String id)` | Start an `IntegrationBuilder` |
| `isReady()` | Whether BridgeLib finished common setup |
| `whenReady(Runnable)` | Run now if ready, otherwise after common setup |
| `describe()` | Summary string of present integrations, or `none` |

`IntegrationInfo` is a record: `id`, `modId`, `present`, `version` (`Optional<String>`), `capabilities` (`Set<Capability>`), plus `has(Capability)`.

```java
if (BridgeOptimization.isPresent(OptimizationMod.MODERNFIX)) { }

Optional<String> embeddium = BridgeOptimization.version(OptimizationMod.EMBEDDIUM);
boolean recent = BridgeOptimization.isVersionAtLeast(OptimizationMod.OCULUS, "1.7.0");

boolean lowMemory = BridgeOptimization.hasCapability(Capability.MEMORY_OPTIMIZATION);

BridgeOptimization.whenReady(() -> BridgeLib.LOGGER.info(BridgeOptimization.describe()));
```

### `ModVersion`

Version helper. It takes the first dotted numeric sequence of a version string and ignores the rest, so `0.3.31+mc1.20.1` becomes `0.3.31`.

| Method | Description |
|---|---|
| `parse(String)` | `int[]` of the numeric parts |
| `compare(String, String)` | Missing parts count as 0 |
| `isAtLeast(String actual, String minimum)` | Convenience comparison |

### Custom integrations

Use the builder:

```java
BridgeOptimization.integration("mymod_culling")
        .modId("someoptimizer")
        .capabilities(Capability.ENTITY_CULLING)
        .onDetected(() -> { })
        .register();
```

| Builder method | Description |
|---|---|
| `modId(String)` | Mod id to check in the mod list |
| `capabilities(Capability...)` | Declared capabilities |
| `presentWhen(BooleanSupplier)` | Custom presence check instead of the mod list |
| `version(Supplier<String>)` | Custom version source |
| `onDetected(Runnable)` | Called once when the integration is found to be present |
| `build()` / `register()` | Create the integration / create and register it |

Either `modId` or `presentWhen` is required. Ids must match `[a-z0-9_.-]+`. Registering an id twice throws `IllegalStateException`. You can also implement `OptimizationIntegration` directly (`id`, `modId`, `capabilities`, `isPresent`, `version`, optional `onDetected`).

`onDetected` runs once per integration during BridgeLib's common setup, or immediately when registering later. Exceptions in it are caught and logged.

### Render policies

`BridgeRenderPolicy` stores per-object policies. It has no client dependencies.

| Method | Description |
|---|---|
| `forBlock(Block, RenderPolicy)` | Policy for a block |
| `forBlockEntity(BlockEntityType<?>, RenderPolicy)` | Policy for a block entity type |
| `forEntity(EntityType<?>, RenderPolicy)` | Policy for an entity type |
| `resolve(Block)` / `resolve(BlockEntity)` / `resolve(Entity)` | Current policy, `RenderPolicy.DEFAULT` if none |

Block entity resolution order: block entity type policy, then block policy, then default. Setting `DEFAULT` removes the entry.

`RenderPolicy` is a record `(boolean cullable, boolean renderInShadowPass)` with constants:

| Constant | cullable | renderInShadowPass |
|---|---|---|
| `DEFAULT` | true | true |
| `ALWAYS_VISIBLE` | false | true |
| `NO_SHADOW` | true | false |
| `ALWAYS_VISIBLE_NO_SHADOW` | false | false |

Policies do not change vanilla or other mods' rendering. They are read by `BridgeRenderCompat.shouldRender`, which your own renderers call.

```java
BridgeRenderPolicy.forBlockEntity(MyBlockEntities.RING.get(), RenderPolicy.ALWAYS_VISIBLE);
BridgeRenderPolicy.forEntity(MyEntities.BOSS.get(), RenderPolicy.NO_SHADOW);
```

## Client API

Package: `com.bridgelib.api.client`. Client only.

### `BridgeRenderCompat`

| Method | Description |
|---|---|
| `isShaderPackActive()` | Oculus shader pack in use |
| `isRenderingShadowPass()` | Oculus shadow pass in progress |
| `isChunkRendererReplaced()` | Embeddium is installed |
| `isEntityCullingActive()` | Entity Culling is installed and enabled (assumed enabled if its API has no state query) |
| `isBatchingAvailable()` | ImmediatelyFast API is linked |
| `currentQuality()` | Current `EffectQuality` |
| `isCulled(Entity)` / `isCulled(BlockEntity)` | Cull state from Entity Culling; `false` if it cannot be queried |
| `shouldRender(Entity)` / `shouldRender(BlockEntity)` | Applies the render policy: returns `false` in a shadow pass when the policy forbids it, or when the object is culled and the policy is cullable |
| `markBlockDirty(BlockPos)` / `markBlocksDirty(BlockPos, BlockPos)` | Schedule a chunk rebuild for the area; runs on the render thread. Works with Embeddium because it goes through the vanilla level renderer |
| `withHudBatching(Runnable)` | Run the action inside an ImmediatelyFast HUD batch. Starts a batch only if none is active and ends only a batch it started. Without ImmediatelyFast the action runs unchanged |
| `flushBatches()` | Force ImmediatelyFast to draw buffered data |

```java
if (BridgeRenderCompat.shouldRender(blockEntity)) {
    renderExpensiveParts();
}
BridgeRenderCompat.withHudBatching(() -> drawHud());
```

### `BridgeClientHooks`

| Method | Description |
|---|---|
| `onRenderStage(Stage, Consumer<RenderLevelStageEvent>)` | Hook with `HookOptions.DEFAULT` |
| `onRenderStage(Stage, HookOptions, Consumer<RenderLevelStageEvent>)` | Hook with options |
| `onRenderStage(Stage, HookOptions, BiConsumer<RenderLevelStageEvent, RenderFrameState>)` | Hook that also receives the frame state |
| `onClientTick(int intervalTicks, Runnable)` | Runs at the end of every N-th client tick |
| `onShaderStateChanged(Consumer<Boolean>)` | Called with the new state when the shader pack is switched on or off. Polled every 5 ticks, only while listeners exist |

Every method returns a `HookHandle`; call `unregister()` to remove it. Hooks run in registration order. A hook that throws is removed and logged once. Stages with no registered hooks return immediately.

`HookOptions` is a record `(boolean skipInShadowPass, boolean requireNoShaders, EffectQuality minimumQuality)`.

| Item | Value |
|---|---|
| `HookOptions.DEFAULT` | skip shadow pass, shaders allowed, minimum quality `LOW` |
| `withShadowPass(boolean render)` | Allow or skip the shadow pass |
| `withoutShaders()` | Skip while a shader pack is active |
| `withMinimumQuality(EffectQuality)` | Minimum quality |

`RenderFrameState` is a record `(boolean shaderPackActive, boolean shadowPass, EffectQuality quality)`.

### Effect quality

`EffectQuality` has the values `LOW`, `MEDIUM`, `HIGH` (ordered) and `isAtLeast(EffectQuality)`. It is derived automatically:

| Condition | Quality |
|---|---|
| Graphics set to Fast | `LOW` |
| A shader pack is active | `MEDIUM` |
| Otherwise | `HIGH` |

`BridgeVisualEffects.setQualityOverride(EffectQuality)` replaces the automatic value; pass `null` to go back.

### `BridgeVisualEffects` and `VisualEffect`

| Method | Description |
|---|---|
| `register(VisualEffect)` | Register an effect. A duplicate id throws `IllegalStateException`. Returns a `HookHandle` |
| `unregister(ResourceLocation)` | Remove an effect |
| `get(ResourceLocation)` / `isRegistered(ResourceLocation)` | Lookup |
| `setQualityOverride(EffectQuality)` / `currentQuality()` | Quality control |

`VisualEffect` methods: `id()`, `stage()`, `render(EffectContext)`, optional `minimumQuality()` (default `LOW`) and `renderInShadowPass()` (default `false`). The helper `VisualEffect.of(id, stage, minimumQuality, renderer)` builds one from a lambda.

`EffectContext` is a record `(PoseStack poseStack, Camera camera, Frustum frustum, float partialTick, RenderFrameState state)` with `quality()`, `shaderPackActive()`, `shadowPass()`.

An effect that throws is unregistered and logged.

```java
BridgeVisualEffects.register(VisualEffect.of(
        BridgeLib.id("glow"),
        RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS,
        EffectQuality.HIGH,
        context -> drawGlow(context.poseStack(), context.camera())));

HookHandle handle = BridgeClientHooks.onRenderStage(
        RenderLevelStageEvent.Stage.AFTER_PARTICLES,
        HookOptions.DEFAULT.withMinimumQuality(EffectQuality.MEDIUM),
        event -> { });
BridgeClientHooks.onClientTick(20, () -> { });
BridgeClientHooks.onShaderStateChanged(active -> rebuildCaches());
```

## Internal classes

Not part of the stable API; listed for orientation.

- `BridgeLib`: registers built-in integrations, initializes Curios hooks, starts client hooks through `DistExecutor`, marks integrations ready in `FMLCommonSetupEvent`, logs which integrations were found. Also exposes `MOD_ID`, `LOGGER`, `isLoaded(String)`, `id(String)`.
- `DynamicRecipeInjector`: `register(ResourceLocation, JsonElement)`, `register(ResourceLocation, Supplier<? extends JsonElement>)`, `unregister`, `isRegistered`, `size`. Serves recipes from an in-memory data pack added through `AddPackFindersEvent`. The snapshot is built lazily the first time the pack is read.
- `RecipeJson`: JSON helpers for stacks, fluids and conditions.
- `CuriosHooks`: handler registries for Curios events.
- `IntegrationManager`: registry of optimization integrations, ready state and callbacks.
- `RenderDispatcher`, `ClientBootstrap`: client event listeners that drive the hooks and effects.

## Building

Requires JDK 17.

```
./gradlew build
```

On Windows PowerShell use `.\gradlew build`. The jar is written to `build/libs/bridgelib-<version>.jar`. Upload that file, not the `-sources` jar.

Compile-time dependencies (all `compileOnly`, not shipped inside the jar):

| Mod | Source |
|---|---|
| JEI 15.20.0.106 | BlameJared Maven |
| EMI 1.1.22+1.20.1 (api) | TerraformersMC Maven |
| Jade 11.x | CurseMaven (`curse.maven:jade-324717:<file id>`) |
| Curios 5.9.1+1.20.1 (api) | Illusive Soulworks Maven |

The optimization mods are not compile dependencies.

`gradle.properties` may contain `org.gradle.java.home` pointing to a local JDK 17. Remove or change that line on other machines.

## Limitations

- No networking module. Jade server data uses Jade's own channel.
- EMI changes apply only while EMI registers plugins; later changes need an EMI reload.
- Recipe JSON targets Create 0.5.x and Farmer's Delight 1.2.x on 1.20.1.
- Embeddium, ModernFix and FerriteCore integrations only provide detection, versions and capabilities.
- Entity Culling cull state works only when the installed version exposes the probed classes; otherwise `isCulled` returns `false`.
- Oculus detection depends on an `IrisApi` class being present under one of the probed names.
- Jade server data entries are matched by registration order, so the order must be identical on both sides.
- `RenderPolicy` is advisory: only code that calls `BridgeRenderCompat.shouldRender` is affected.

## Troubleshooting

| Problem | Cause and fix |
|---|---|
| `Could not find ... jade` during build | Jade coordinates changed; use the CurseMaven line from the CurseForge file page |
| `JAVA_HOME is set to an invalid directory` | `JAVA_HOME` points to a missing JDK; set it to the JDK 17 folder or fix `org.gradle.java.home` |
| `Unsupported class file major version` | Gradle runs on the wrong Java; use JDK 17 |
| Recipes do not appear | Registered too late, or the target mod is not installed (the mod-loaded condition skips them) |
| Jade server data does not show | Not registered on both sides, or registered in a different order |
| Client class error on a server | A class from `com.bridgelib.api.client` was referenced in common code |

## Verification status

- 1.0.0 functionality was tested in a client by the project author.
- 1.0.5 and 1.1.0 were written against the upstream sources of Create, Farmer's Delight, Jade, Curios, EMI, Iris and ImmediatelyFast and checked for syntax. They have not been confirmed by game testing in this document. Test them with each supported mod combination before a release.

## License

MIT
