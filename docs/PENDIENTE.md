# Pending work

What players have asked for and what is still owed, so nothing gets lost between versions. Source: the comments on
the CurseForge page (read 2026-10-12, 2026-10-18 and 2026-12-06), the Discord forum #issues-problemas (2026-12-06), the GitHub issues, and what was deferred while working. Tick an item off in the
commit that finishes it, and add the date when the list is read against the comments again.

## Where things stand

2.2.1 was released on 2026-10-19 (tag `2.2.1`). Since then, unreleased: the glow split for the upcoming bloom mod
(e70b133, on `main`, not pushed) and the ModernFix fix (08d533c, branch `hotfix-2.2.2`, tested on every loader
2026-12-06). Neither goes out alone: the next release is one large update, out with the 26.4 port. Fabric Loader
stays at 0.19.2 and the Fabric API floors as in 2.1.1; local bumps for test mods never ship.

## Next, in order (the large update, read against every source 2026-12-06)

1. **The ecosystem changes that break us**:
   - The bloom mod is now MC2 - Vanilla Atmosphere, id `mc2_vatmosphere` (was `mc2_vbloom`, `mc2_ubloom` before):
     its glowing-block and coloured-light keys moved with it (2026-12-15).
   - Real-time shadows left Polytone (gone from every version but 1.21.11) for the Polytone Shadows addon the user
     maintains: done for 26.2 (PolyShadowsCasterMixin, tested 2026-12-06 with 0.4.3), ready for 26.1.2 and 1.21.1;
     test each as the addon ships for it, and 26.3 once it exists there (the renderer draws otherwise on 26.3).
   - Polytone reworked its coloured lights (LightShaderPatcher gone from 1.21.1 5.3.x, 26.1.2 6.9.x, 26.2 6.11; its
     PolytoneRenderHooks.patchSodiumChunkShader now holds them): the Sodium copy gets them through the same hand as
     everything else (2d21ea5), tested on 26.2 with Sodium 2026-12-06, GPU and CPU alike. PolytoneColoredLight stays
     for the older Polytone releases (LightShaderPatcher, no hooks: never both). Tested 2026-12-06 with and without
     Sodium on 26.2 (6.11), 26.1.2 (6.9.4) and 1.21.1 (5.3.8, foliage_legacy patched by Polytone itself): done.
     26.3's Polytone keeps them off (Vulkan).
   - Iris 1.12 on 26.3: done on OpenGL and on the game's Vulkan backend, from Mattelo01's patch (b0aeced and the
     commit after it, tested 2026-12-07 with Iris 1.12.3 and Sodium 0.9.4); Iris 1.11 leaves the foliage still under a
     pack. Without a pack the GPU foliage already ran on Vulkan. Left: answering Mattelo01 and Capp on Discord;
     Polytone 6.8.6 does not run with Sodium 0.9.4: test with Polytone 6.9.0.
2. **The 26.4 port**, once it is out: research first, then small steps, as every port.
3. **Bugs** (below, "Bugs still open"), crashes and the most reported first: the stutter reports (40, Discord,
   CurseForge).
4. **Small requests**: done 2026-12-07 (the player's blacklist, water and the wind, the cut vine; see "Done"). Owed:
   a smoke test of the blacklist screen on every other version and loader, tested on 26.3 only.
5. **Compatibility layers and plant mods** the user picks for the update; the rest stays for small drops after it.
6. **Release**: changelog, full build, tag, and the answers for CurseForge, GitHub and Discord.

## Small drops: plants of other mods

Block registration only (`ModCompatRegistry`), so these can go out as small releases on their own. Already known:
Biomes O' Plenty, Serene Shrubbery, No Man's Land, Farmer's Delight, Snow! Real Magic. The 2.2.2 pass (branch
`hotfix-2.2.2`, 2026-12-07/08) added the fourteen ticked below, each tested in game with a datapack of test rows.

- [x] Regions Unexplored -- Dreigin. Promised for "the next update". Done 2026-12-08 (854cef3).
  https://www.curseforge.com/minecraft/mc-mods/regions-unexplored
- [x] Oh The Biomes We've Gone -- jaydonthewarrior. Promised. Done 2026-12-08 (eb88d77).
  https://www.curseforge.com/minecraft/mc-mods/oh-the-biomes-weve-gone
- [x] Sizeable Foliage -- jaydonthewarrior. Promised. Done 2026-12-08 (b76cd2d).
  https://www.curseforge.com/minecraft/mc-mods/sizeable-foliage
- [x] Project: Vibrant Journeys -- jaydonthewarrior. Promised. Done 2026-12-08 (9a90f2c).
  https://www.curseforge.com/minecraft/mc-mods/project-vibrant-journeys
- [x] Immersive Weathering -- jaydonthewarrior. Not answered yet. Done 2026-12-08 (47eb526).
  https://www.curseforge.com/minecraft/mc-mods/immersive-weathering-forge
- [x] Cobblemon -- asked for by the user, 2026-10-12. Done 2026-12-08 (9509ad3).
- [x] Nature's Spirit -- MythicalMontie, 2026-10-15 (answered "already in the list"). Done 2026-12-08 (d1cdfbc).
  https://www.curseforge.com/minecraft/mc-mods/natures-spirit
- [x] Neapolitan, its strawberry bushes -- RedBlueLion, GitHub issue 31. Also asks how to make a block sway through
  the Sway API. Done 2026-12-08 (a3077a1).
- [ ] Modded foliage in general -- StayStrange, Mysticpasta1. Ask which mods when they come back.
- [x] Hybrid Aquatic, Hearth and Harvest, Extra Delight -- Maltshakes, CurseForge 2026-10-20. Done 2026-12-08 (c90a7ae, 4f3fe93, e1a1fd2).
- [x] Cultural Delights -- Ebaync, CurseForge 2026-11-16. Done 2026-12-08 (3c4d5db).
- [x] Bountiful Fares, Sweety's Garden -- Hikine, CurseForge 2026-10-24. Done 2026-12-08 (6d87640, f88cb5a).

## Compatibility layers

- [ ] Colorful Lighting, and its Sodium edition -- jaydonthewarrior: the foliage does not take the coloured light.
      Promised. https://www.curseforge.com/minecraft/mc-mods/colorful-lighting
      https://www.curseforge.com/minecraft/mc-mods/colorful-lighting-sodium
- [ ] Dynamic lights on 1.20.1 Forge -- tnathanro: broken lighting on the foliage with "Dynamic Lights"
      (atomicstrykergrumpy) and "Sodium/Embeddium Dynamic Lights" (Txni). Promised a fix or a layer.
      LambDynamicLights on 26.3 needed no layer; these two are other mods and were never looked at.
- [ ] Chunks Fade In -- RAPTORE, and a GitHub issue: the foliage should fade in with the chunk. Promised for the next
      update.
- [ ] Chunk Animator -- asked for by the user, 2026-10-12: as with Chunks Fade In, which has a fork of the same
      chunk animation, the foliage has to follow the chunk's animation, or the plant floats in place while its chunk
      flies in. One layer may serve both.
- [ ] Terrain Slabs on 1.21.1 (3.1.2) and 1.20.1 (4.0.3-beta) -- another design than 1.21.11 and later: no
      OnTopHelper, the plant is lowered through BlockState.getOffset, which the mesher already reads. Read from the
      jars, never seen in game: a "not a version the GPU renderer knows" warning is logged for nothing, and the sway
      is weighed from half a block too high, so a plant on a slab likely sways less. 1.21.11 to 26.3 are fine.
- [ ] Ecliptic Seasons -- Baronman, and Dubk (2026-10-18, not answered): snow-covered plants, as Snow! Real Magic
      has; the leaves sway under snow that does not. Dubk also runs Living Wind, which speeds the leaves up in rain.
- [ ] MoreCulling and CullFewerLeaves -- 123happily, GitHub issue 27: the leaves the renderer waves are shaded
      otherwise than the culled ones around, so the edge of the area shows as it moves between chunks.
- [ ] Nvidium -- on the author's list; jars for 1.21.1 to 26.3 are in `versions/`. Deferred by the user until after
      2.2.0. The 26.3 issue reporter (cbbg crash) runs it and sees stutter.
- [ ] Luxium -- on the author's list.
- [ ] Windlink -- one request; answered "maybe in the future". https://modrinth.com/mod/windlink
- [ ] Better Foliage / RLCraft-style foliage mods -- Flockofbunnies, CurseForge 2026-11-26.
- [ ] Put A Plug In it! (PAPI) on 26.3 with the game's Vulkan backend -- Capp, Discord: GPU foliage invisible, likely
      PAPI. Belongs with the Vulkan research of item 1 above.
- [ ] Ashen resource pack (plant variant textures) -- Werewolf25, twice: tall grass and the variants of flowers do not
      move with it. Not answered yet.

## Bugs still open

- [ ] Particle Rain, 26.2 Fabric -- MrKiddo, on 2.1.0. Logs https://mclo.gs/qmB4uFp and https://mclo.gs/shyBZtP.
      Not Particle Rain: a NullPointerException of ours in `followRain` ("section" is null), with the same in
      `isVisible` from the shadow callback just before. Rain's shelter check walked the layout last uploaded, which
      could name a slot emptied since; it only runs while it rains with the weather wind on, hence "wind off fixes
      it". Fixed by 74e8cce, which is in 2.1.1. Owed: tell him to update, and tick this when he confirms.
- [ ] GitHub issues to close: 26 and 28 (rain crash, fixed in 2.1.1), 18 (Sable, 2.2.0), 33 (2.2.1), 11 (1.21.10 was
      never a supported version). Issue 23 (NeoForge 1.21.1, on 2.0.0 with Particle Rain and AeroWeather): ask to
      retry on 2.2.1. Issue 20: the licence differs between Modrinth, GitHub and fabric.mod.json; the user decides.
- [ ] Random crashes since 2.0 -- emurp, lev08962, imessentiallyalex, FineARC, Quantum2001 (24-27 Sep, before
      2.1.1). No crash report from any. RAPTORE says turning the wind off stops them, which is the signature of the
      bug above: most likely the same one, fixed in 2.1.1. Not proven without a report; ask them to retry on 2.1.1
      or newer. FineARC gave a mod list (NeoForge, with Create Aeronautics, which runs on Sable).
- [ ] Dark waving foliage on 1.20.1 Forge -- Mysticpasta1: no shader or resource pack, a 1900-mod pack. Not
      reproduced 2026-12-07 with Embeddium and Oculus (shaders off): no step in brightness at the GPU area's edge, in
      sun, shade, torchlight, smooth lighting on or off. Postponed: ask for a screenshot, the mod's version and the mod
      list with the release answers.
- [ ] Stutter on 26.3 with Nvidium, C2ME and AsyncParticles -- GitHub issue, same report as the cbbg crash. Ask for a
      spark profile on 2.2.0.

- [ ] Grass and ferns invisible near the player on PojavLauncher (Android, 26.3 Fabric with Sodium) -- wihxjie,
      GitHub issue 29. Flowers are fine. Likely the mobile GL driver; not looked at.

- [ ] Stutter crossing chunk borders, GPU mode -- axtrough (GitHub issue 40, Fabric 26.3, alone with Sodium and
      Sway), ChaosMakerMLG (spark: light updates as plants turn animated, worse with LambDynamicLights or Scalable
      Lux), melcxre (CurseForge and Discord, NeoForge 1.21.1, 300+ mods, GpuFoliageRenderer.draw), Snow (Discord),
      Bramblejack (CurseForge, 3060 Ti). The most reported problem now.
      Measured 2026-12-07 on 26.3 Fabric with Sodium (the timing file now also logs every frame over 30 ms with the
      renderer's share of it): walking and flying across borders, one slow frame in 80 s (32 ms, 8 ms ours); each
      border is a burst of about 40 sections spread over 20-30 frames, the slowest section 13 ms. Slow frames only
      on joining (the first 631 sections over 6 s, single sections 10-35 ms while the code is still cold). Likely
      fixed by the light cache (e00201f); a section is never split, so a weak CPU still pays its slowest section in
      one frame (multi-threaded meshing, deferred). Owed: ask the reporters to retry on the update, with the
      mc2-foliage-timing file if it still stutters, and send the log.
- [ ] Wind-blocking geometry (shelter) does nothing on 1.20.1 Forge -- Emiwiiix, CurseForge 2026-11-09 and 12-03:
      plants in a closed room still sway in the wind. Not a bug: tested 2026-12-07 on Forge 1.20.1, the shelter holds
      rain's wind off indoors; what still moves is the calm sway, which never read the shelter, by design. Owed, with
      the release answers: say so, and that calm sway outdoors only would be weighed only if it costs no performance
      (the shelter meshed always costs about 60 % more per section; sky light alone stills plants under any roof).
- [ ] Two freezes while a Sable object went through leaves -- manonillusts, CurseForge 2026-10-31. Not looked at.
- [ ] Discord issue posts still open from before 2.1 (26.2 invisible grass on 2.0.0, Forge 1.20.1 crash on 2.0.0
      without Sway, "2.0 features go crazy"): fixed since or not ours; ask to retry on the update.

## Features asked for

- [ ] A slight blur between pixels of waving blocks -- BotLogged, GitHub issue 39. (Turning waving off for chosen
      blocks, asked in the same issue, is done: the blacklist.)
- [ ] A block tag for the interactive blocks -- emihead, GitHub issue 36. (The example recipe found in
      `data/modtemplate` is gone, with the rest of the template's data generation.)
- [ ] Interactive leaves -- Bora, for mods like Passable Foliage. Answered "probably not".

## Deferred by us

- [ ] Multi-threaded meshing.
- [ ] GPU area that follows the zoom.
- [ ] Sable: release sub-levels that are far away; sub-levels in Polytone's shadow map; a swing for a piece spinning
      in place.
- [ ] Snow! Real Magic on 1.21.11, 26.2 and 26.3, once it ships for them.

## Closed, not to be reopened

- Shine and ImmersiveFX: no support of any kind, the user's call (2026-12-08): they took other developers' assets and
  systems, original file names included. Requests get a polite refusal ("no support for mods with stolen content");
  GitHub issue 41 (akato-the-dragon, Shine) is answered so with the release after 2.3.0.

- VulkanMod on 1.20.1: dropped. VulkanMod is supported from 1.21.1 to 26.1.2.
- VanillaBackport with VulkanMod: not worked around.
- Sable with VulkanMod: Veil needs OpenGL, so Sable does not start there. Nothing on our side.

## Done, for the record

- The player's blacklist -- big-duckie (GitHub issue 42), BotLogged (issue 39), Baronman (block states). A
  "Blacklist..." button opens a screen of lines, each a block id, a `#tag` or a block state
  (`minecraft:tall_grass[half=upper]`), with No interaction, No animation or Fully disabled; the blocks SwayRemovals
  takes out show first, fixed (big dripleaf stays there: its leaf is a platform the game tilts). Unknown text shows
  red, and ids, tags, properties and values are suggested as typed, as the chat does. No interaction skips the block
  where Sway works out pushes (SwayEngineMixin), so GPU and CPU alike with no reload; the near sections holding a
  changed block are meshed again. Tested 2026-12-07 on 26.3, GPU and CPU.
- Seagrass swayed in the storm as if in air -- big-duckie, GitHub issue 42: every plant holding water (seagrass, kelp,
  waterlogged plants) gets none of the weather's wind, and leaves under water none either, corner by corner, those at
  the surface less the more water is around; the calm sway stays, as a current. Tested 2026-12-07 on 26.3.
- No Man's Land's cut vine (the last block of a sheared swamp vine stayed still) -- Hikine and VirtualVessel,
  CurseForge 2026-11-05: registered as a hanging vine that follows the leaves, as BOP's willow vine. Tested 2026-12-07
  on 1.21.1 NeoForge.

- Waving intensity below 0.5 -- itsMarkiS, GitHub issue 32. The slider now goes down to 0.1, and scales the calm
  sway only: the weather wind blows as at 1.0 whatever it is set to (the user's call: whoever turns the wind on wants
  it to blow). Shaders compiled offline (26.3, 1.21.11-26.2, 1.21.1, 1.20.1); tested 2026-12-07 on 26.3, with a pack
  too.
- The template's example recipe in `data/modtemplate` -- emihead, GitHub issue 36: removed with the empty Fabric data
  generator, the generated folders and the build wiring behind them (2026-12-07). The block tag asked in the same
  issue stays open under "Features asked for".
- GPU mode: plants did not react to the player -- axtrough and AkselGlyholt, GitHub issue 22 (NeoForge 1.21.1, on
  2.0.0). The mod list has Sable 2.0.5, so Veil, which rebuilt our shader and left the pushes' block unbound: fixed
  by 8c57e81, in 2.2.0. Confirmed 2026-12-07 on 1.21.1 NeoForge with Sable 2.0.6, Sodium and Iris, Veil's dynamic
  buffers on too. Owed: ask them to update to 2.2.1 or newer, and close the issue once they confirm.
- "Foliage burst" lines in the log -- manonillusts, CurseForge 2026-10-31. Since 2.2.0 they went to the debug log
  only, which Forge and NeoForge keep for every player, measuring every burst. Now nothing is measured nor written
  anywhere unless the file mc2-foliage-timing stands in the game's folder, and then to the ordinary log. The
  vertices' weights are timed from 26.1.2 too (they read 0). Tested 2026-12-07 on 26.3, with and without the file.
- Stacked small dripleaf broke its stem as it swayed -- Maltshakes, GitHub issue 35 (NeoForge 1.21.1, Terralith). Sway
  holds every plant at its own base; any plant standing on another (also WWOO's dry grass on tall grass) is now held
  with the whole column at the bottom plant's anchor and sways as one stalk. Pushes are read at the bottom plant, so
  touching the top does nothing: accepted by the user. Tested 2026-12-07 on 26.3 (calm, rain, thunder, pushes; lone
  plants, vines, cave vines and the Sway removals unchanged).
- Saplings invisible once placed until another is placed -- kota, Discord (26.3 Fabric, with Sodium). Block Motion
  animates a placed block through the terrain mesher, which the GPU foliage's mesh used too, and baked the plant
  posed small; Block Motion asks for the rebuild once the block is still through setBlocksDirty, which Sodium
  overwrites, so it never reached us. Followed now (setBlocksDirty from another mod only). Tested 2026-12-07 with
  Block Motion 0.5.0 and Sodium 0.9.4 on 26.3. Worth telling him: Block Motion 0.5.0 crashes with Iris 1.12.3 (its
  IrisShadowRendererMixin finds no target), not ours.
- GPU foliage washed out with distance under Iris and Complementary -- strolbor (GitHub issue 30, 26.2 and 26.3,
  confirmed by two more), K. and Kefsa (Discord, 26.1.2). Iris declares `mc_chunkFade` as -1 in a program outside
  Sodium's chunk shaders, as our copy is; Complementary stores the fade and fogs whatever is still fading, more with
  distance, so the foliage past a chunk and a half went to the fog's colour. The copy now reads 1 (Iris prints the
  constant as `-1.0f`). Tested 2026-12-07 on 26.2 and 26.3: GPU and CPU alike under Complementary, BSL and every other pack
  the user has.
- Serene Seasons: GPU foliage invisible near the player with biome blend off -- CptRohr, GitHub issue 38, reproduced
  by MrScopes. Its grass and leaf colours carry no alpha; from 26.1.2 the block renderer multiplies the tint's alpha
  into the vertex, so the plant was cut away. The colour is made opaque as Sodium does. The player's patch also
  handed "orphaned" sections back on a timer: left out, no cause shown and it would fight the takeover after each
  sub-season's allChanged. Tested 2026-12-07 with Serene Seasons 26.1.2.0.4 (0.6 to 0.8 overflow the stack in
  single player on their own, in MixinBiomeClient.onHasPrecipitation).
- Veil (Sable's, 1.21.1) failed to recompile foliage_legacy once its dynamic buffers were on -- hiimrickross, GitHub
  issue 43. Veil's GLSL processor rewrites the shader and dropped the brackets of the WIND_DIRECTION macro (a choice),
  so `.y` bound to one branch; now a function. Veil 4.3.2 and 4.5.2 alike; tested 2026-12-07 with
  `/veilc buffers enable all`.
- Sodium and Embeddium -- HappyMeek, Golden0Eye, VoidMonitor, awesomedeity, Placeholder.
- Forge 1.20.1 -- Jerya_, WhatIsThisNikol, sleepy_yalow35, ProducerMZ.
- 26.3 port.
- Blacklist and whitelist, vines and glow lichen included -- Baronman, Mhikusess.
- Farmer's Delight plants -- Unsandboxed_Dev (never answered on the page).
- cbbg crash on 26.3 when a shader pack is turned off -- GitHub issue, fixed in e3491eb for 2.2.0.
- VulkanMod: GPU foliage vanished while a whole region was in view (over 65536 vertices in one draw, VulkanMod's
  16-bit index buffer) -- 66f49c0, for 2.2.1.
- Polytone's coloured lights (Polylights) on 26.1.2, 26.2 and 1.21.1, and its moved shadow map -- 12d68af and
  d66ac6e, tested 2026-10-18. On 1.21.1 with Sodium cut-out cross plants cast no shadow into Polytone's map,
  vanilla's torches included: Polytone 5.1.3's own.
- Crash on 26.2 with Iris 1.11.2 (GitHub issue 33), whose shadow callback is newer: with that Iris the foliage stays
  in the chunk mesh, still, while a pack is loaded (tested 2026-10-18). Updating Iris brings the sway back.
- Crash on 1.20.1 Forge with Oculus when a pack's settings change -- MythicalMontie (Euphoria Patches,
  mclo.gs/f0vUufs): the shadow pass drew with the programs of the destroyed pack. Tested 2026-10-18. Not answered.
- ModernFix's dynamic resources (1.20.1 Forge, 1.21.1 and 26.1.2 NeoForge, and its fork on 1.21.11-26.3): startup
  twice as long and plants drawn twice or still -- Bramblejack (GitHub issue 37, CurseForge), Hikine,
  thirsty_ramanujan521395, big-duckie. 08d533c on hotfix-2.2.2, tested 2026-12-06; out with the large update.
- Plants drawn twice, one moving and one still, on Forge (and NeoForge) depending on the number of mods -- GitHub
  issue 34 (ItsNonya, over 42 mods), Beybok (large modpack), and likely mitzukishogunumu ("past 81 mods"). Forge
  orders the mods' model hooks by load order, which flipped with the mod count; the mod now loads after Sway.
  Reproduced and tested 2026-10-19.
