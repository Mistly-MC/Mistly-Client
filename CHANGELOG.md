# Changelog

What changes in game with each release of Mistly Client.

## Unreleased
- Server list, on every version: all your servers are pinged at the same time. A few servers that were off kept the others on "Pinging..." for up to 30 seconds, and since 1.17 a slow DNS also held back the server you were joining
- Fixed: on 1.7.10, 1.8.9 and 1.12.2, after about 25 servers pinged, servers such as mcpvp.club or funcraft.net could no longer be reached for a while. On 1.8.9 and 1.12.2, the first look at the list no longer shows "Can't connect to server" for servers that are on
- Fixed: from time to time, a server that was on stayed on "Pinging..." or could not be joined, mostly on old versions: Minecraft spoke to it before its own connection was ready
- New Lyrics module, on every version: the words of the song playing on your computer, letter by letter as they are sung. Each line comes somewhere else on your screen, in its own way; or big in the world, in front of you; or in a frame you place yourself. Off by default: while it is on, the title and the artist of the song are sent to LRCLIB, a free lyrics database. Windows only, like the Music module
- The boss bar can be moved: an Ender Dragon bar shows in the Right Shift editor, put it where you want at the size you want. The dragon, the Wither, the raids and the servers' own bars follow it
- Waypoints: a distance from 1000 m on is written in kilometres ("1.1 km")
- An invitation to a friend's world now has a "Join" button, in the conversation and in the notification. In a menu, click it; while you play, press End to join or Delete to decline. The keys can be changed in the controls. Minecraft 1.20 and later
- New mini-map, on every version: round or square, with the ground shaded by its relief and the water by its depth, a pointer like the one of Minecraft's maps, the compass around it, your position and the biome under it. Three zooms, and it keeps what it has seen around you while you walk. It shows nobody, and nothing of the ground in the Nether, so it stays allowed on servers
- New waypoints, on every version: press Page Up to mark where you are. Each point shows in the world, with its distance and a beam of light, and on the mini-map. Name it, pick its color and its icon among all the items of Minecraft, type its coordinates, hide it or copy it from the new "Waypoints" page, which Page Down opens. The further a point is, the smaller it is shown: the far ones are only a small icon, until you look at them (it can be turned off). Each world and each server keeps its own, and your last death is marked for you
- Waypoints can color blocks: choose "Colored blocks" on a point, then left click the blocks in the world and press Enter. They take the color of the point, and stay hidden behind walls. Up to 256 blocks for each point
- Your modules, their settings and your five presets are now the same in every version and every modpack: turn a module on in 26.3 and it is on in 1.8.9 too. The first time, the settings you changed last are the ones kept. Your keys stay as they are in each version
- Items on the ground: a flower or a sapling that a server's resource pack shows as a whole block no longer floats, huge, above the ground with "Item physics" or "2D items". It has the size of an item, and stands on the ground
- Chat module: selecting messages with the mouse and copying them, or right-clicking one to copy it, works again
- Fullbright: the Warden's darkness no longer turns the whole screen black every few seconds. Its fog stays

## 1.0.51
- Wardrobe: your Minecraft capes follow the account you play with, and a cape you just received shows up when you open the wardrobe again, without restarting the game
- Dark shades in the wardrobe, with the hats: black sunglasses in one piece, close to the face, on every version
- The emote wheel is now a ring: each emote has its slice, the one you point at turns white, and your character tries it on in the middle
- New option "Confirm before leaving", off by default: the pause menu asks before you leave a server or a world, so a wrong click does not throw you out
- A new look for the whole client, black and quiet like Mist ID, on every version from 1.7.10 to 26.4: the loading, the main menu, the settings, the wardrobe, the conversations, the profiles, the emote wheel, the HUD editor, and the game's own menus
- New loading screen: a plain white Mistly cloud over the night landscape of the launcher, which slowly goes by while the game loads. Under the bar, the memory the game takes and how much it makes your processor work
- A second main menu: your character, as tall as the window and waist-deep in a sea of clouds, waves at you, then follows your mouse. Mistly Network, with your friends online, and Mist ID have their place on it
- New main menu, the one everybody starts with: laid out like Minecraft's own, one button under the other, over the same night landscape. A button in the corner of each menu switches to the other at once
- Right Shift now opens the HUD editor, your modules right where they are on your screen, over a grid whose squares light up under them. The bar above your hotbar has the rest: undo, redo, put everything back, the "Modules" page with all their settings. Right Shift again brings you back to the game
- The + of that bar, or your inventory key, opens a tray with every HUD module: drag one onto the screen to add it, or click it to show or hide it. Drop a module on your hotbar to put it away
- Placing the HUD is much easier: the module you drag lines up with the grid, with the others, with the edges and with the middle of the screen, and keeps the same gap as its neighbours (hold Alt to put it anywhere). Drag any corner, or scroll, to resize it; right-click it for its settings. Draw a box around several to move them together, push them pixel by pixel with the arrow keys, and undo anything with Ctrl + Z
- All the modules are on a grid, each with a live preview. Click one to turn it on or off, its gear has the rest of its settings. There is a search, and your presets and achievements are there too. The gear of the main menu opens the same grid
- Two menus for the modules, and you choose: the grid, or a panel on one side of the screen that leaves your game in view. In the panel, the module you pick is framed right where it is on your screen, with its settings beside the list, and Right Shift opens it directly. Pick yours with the gear, under "Module menu"
- Wardrobe: hats and wings are shown in 3D, and your character plays the emotes
- New Chat module: put the game's chat where you want on your screen, at the size you want, like any other module. While you write, drag over the messages to select them and press Ctrl + C, or right-click a message to copy it whole
- Seven new PvP modules, on every version unless said otherwise, all off until you turn them on:
  - Toggle sprint / sneak: one press to keep sprinting, or sneaking, one more to stop, and your HUD says which is on
  - 1.7 animations: on 1.8.9, the blockhit, the sword, the bow and the fishing rod look and move as in 1.7, each with its own switch. From 1.12.2 to 1.21.8, your weapon stays up after a hit. Only what you see changes, nothing is sent to the server
  - Hit color: the color and the strength of the flash on a player or mob that is hit
  - Damage shake: your view shakes less when you are hit, or not at all
  - Armor alert: a warning, with a note if you like, when a piece of armor or the item in your hand is about to break
  - Cooldowns: the time before your next pearl or shield, and before your weapon hits at full strength again (1.12.2 and later)
  - Session stats: your kills, deaths, ratio, current streak and best combo since you started the game
- The notifications of Mistly (friends, messages, achievements, clips) now drop from the top centre of the screen with the look of the menus, instead of the game's own box in the corner
- The mouse becomes a hand over the buttons on every version, as in the latest ones, and a text cursor where you can write
- Wardrobe, on 1.7.10, 1.8.9 and 1.12.2 with OptiFine: a switch to show or hide your OptiFine cape
- Your world, with friends (1.20 and later): open your single player world from the pause menu, and your Mistly friends join it with an address in your name, like `steve.play.mistly.cc`, with no port to open. You choose who can come in (your friends, any Mistly player, or only those you invite), invite friends in one click and remove anyone. Offline accounts linked to a Mist ID can open their world and join one too. The address stays in their server list and says when you are away. The world runs on your PC: it is open as long as you play
- Pause menu: conversations, wardrobe, settings and the Mistly players around are together in one corner
- The look of the Mistly screens is yours to choose, with the gear at the top of the modules: their size, their corners (rounded or square), their colour, how much of the game shows through, and a switch that turns off all their animations
- Every Mistly key can be changed on that page too: click it, then press the new one. It says when another action already has that key
- The conversations are now on Insert instead of R, the emote wheel on Home instead of B, and the answers to a piggyback on End and Delete instead of Y and N: other mods hardly ever use those keys. A key you had changed yourself stays where it is
- All these screens can be used with the keyboard alone (Tab, then Enter), and the modules have a cross to close them, besides Escape
- Smoother: drawing the main menu takes about a third of the time it took, and the settings are a little lighter too
- Smoother: on Minecraft 1.8.9 with OptiFine, big servers and lobbies run much faster at a long render distance. The game no longer goes through all the parts of the world the server never sent, several times per image
- Smoother: on Minecraft 1.7.10, 1.8.9 and 1.12.2, the menus outside a world were held at 30 images a second by the game. They now follow your monitor, within the limit of your video settings
- Fixed: on Minecraft 1.7.10, 1.8.9 and 1.12.2, the keys were only right on a QWERTY keyboard: the game goes by the letter there, not by its place. They now go to the right places by themselves, Z, Q, S, D on an AZERTY keyboard, as in recent versions, even if you change keyboard while you play. The keys you chose yourself stay. Going from one of these versions to a recent one, or back, keeps the keys in the same place
- Fixed: on Minecraft 1.15.2, 1.16.5 and 1.20.5 to 1.21.1, your character was too dark in the Mistly menus
- Fixed: names and messages written in some other alphabets could stick out of their place in the Mistly screens
- Fixed: the colour of the Saturation module did nothing when you changed it
- Fixed: emotes that raise both arms, like Cheer, had stripes on the shoulders
- Fixed: on Fabric, from Minecraft 1.16.5 to 1.21.11, the custom crosshair did not show (it only worked on 1.20 and 1.20.1)
- Fixed: on Minecraft 1.14.4, the mini-map did not show
- Fixed: before Minecraft 26.1, the game could crash as it started with a mod that shows the main menu while it still loads, like Remove Reloading Screen
- Fixed: on Minecraft 26.4 and 26.4.1 with motion blur on, the first world you joined closed with "Resource reload failed", and could take all your resource packs off. Motion blur now works there
- Fixed: on Minecraft 1.21.8, motion blur did nothing
- Fixed: from Minecraft 26.1, opening the HUD editor from the main menu, before joining any world, crashed the game when the Totems or Potions module was on
- Conversations: three dots show when your friend is writing to you, and your friend sees when you are writing, in game as in the launcher
- Conversations: a message you have not sent yet is kept when you go to another friend, and one that could not be sent comes back in the box
- Fixed: in the conversations, the message you had just sent came back in the box as soon as you wrote the next one
- Fixed: in the conversations, what you wrote while a message was being sent was lost, one bad answer from the network hid the whole conversation, messages of several lines were flattened, and the launcher's setting for read receipts was ignored
- The game's window and its button in the taskbar have the Mistly icon instead of Minecraft's crafting table (with the Mistly main menu on)
- More frames per second on 1.8.9 and 1.12.2 servers with many players: the player list was prepared in every frame, even with Tab released. In a fight with 30 players around and 100 on the server, 1.8.9 goes from about 308 to 359 FPS
- Fixed: on Minecraft 1.7.10, 1.8.9 and 1.12.2, the resource packs screen opened from a world had black bands around its lists
- Fixed: a server could close your game with a scoreboard line that had a number too long in it, or special characters
- Fixed: Auto GG no longer says "gg" when a player writes the words that end a game, like "Winner:"

## 1.0.50
- New animated cape for our partner Shattered SMP: its purple S stands in front of a shattered amethyst: light runs along the cracks, the crystals sparkle and shards break off toward the bottom, on the cape and its elytra. It unlocks for good once you join shatteredsmp.net with Mistly Client: the game tells you, and the cape waits in the wardrobe (on every version). If you hide your server in the General options, show it while you join: the site has to know you are there
- Mistly SMP (play.mistly.cc), the official Mistly server, is now at the top of your multiplayer server list: added the first time you open the list, or moved up if you already had it. Move it or remove it afterwards and your order stays

## 1.0.48
- Fixed: with clips on, the game could drop to 20-30 FPS on computers with Intel or AMD graphics inside the processor (a player went from 120 to 30 FPS). If recording still costs the game too much, clips now stop and tell you why
- Pause menu: the Mistly players on the same server, with a button to add them as friends, and a profile for each (status, server with a Join button, friends in common), also opened from the heads in conversations. Two new General options: list the people around you, and be visible to them
- Your friends' profiles say where they are (menu, single player, LAN, a server, or hidden); a new General option hides your server
- New Crystal optimizer PvP module: an end crystal you hit disappears at once on your side
- Server columns (General, off by default): the multiplayer screen shows your servers in up to three columns
- Kill sound: type a Minecraft sound id or the name of an .ogg file of config/mistly-sounds, with a test button
- Skins on cracked servers (General, on by default): players an offline-mode server sends without a skin get the skin of the account of their name, and your Mistly cape now shows on those servers
- Wardrobe: Mistly capes keep their full size, the whole middle column scrolls, and cards half out of it are cut at its edge
- Older versions (Forge 1.8.9, 1.12.2, 1.7.10, Fabric 1.14.4 and 1.15.2): the other Mistly players' wings, Minime, bunny ears and emotes, the Mistly cape in place of an OptiFine or Mojang one, network bars, friends messaging, server columns and the typed kill sound; Forge 1.12.2 gets the Totem HUD module
- Fixed: on Forge 1.12.2, 1.8.9 and 1.7.10, the Progress button sent straight back to the achievements; the achievements' button no longer takes a whole tab
- Achievements earned on hyping.fun no longer count
- A frame that takes more than 200 ms is written in the game's log with where the game was stuck, so the stutters players report can be found
- New animated cape for the Mistly team: « Mistly » written down it in Japanese (ミストリー), in blue flames that rise along the cape and its elytra. Only the accounts the Mistly site counts in the team can wear it; the others see it locked in the wardrobe
- Fixed: on Minecraft 1.19 to 1.21.10, the game crashed as soon as the Mistly main menu opened

## 1.0.47
- Fixed: on Minecraft 1.21.11 and 26.x, every Mistly player around with mist wings or a Minime moved the same way (all the wings beating together, every Minime sitting like the last player drawn): each player's cosmetics now move on their own
- Older versions (Fabric 1.14.4/1.15.2, Forge 1.12.2, 1.8.9 and 1.7.10): your official Minecraft capes in the wardrobe, the Minime in another player's skin, and the cosmetics locks, as on the newer versions
- Smoother FPS in fights: the HUD modules now work out their text once a frame instead of three to six times (the Effects module rebuilt every effect line about six times a frame, so the more effects you had, the more FPS it took), and the name tags, wings and official cape no longer rebuild their textures' names every frame
- Fixed: FPS could drop more and more during a game on servers with a leaderboard (sidebar). The Leaderboard module read and sorted the whole sidebar several times every frame; it now reads it at most 20 times a second, on every version (1.7.10 to 26.4)
- The Mistly menu now shows in every modpack: the mods that change or replace the main menu (a modpack's own menu, FancyMenu, buttons added to the title screen) no longer take its place. Turn the Mistly menu off in the Mistly settings to get the modpack's menu back

## 1.0.46
- Minecraft 26.4.1 support (the 26.4 jar now runs on 26.4 and 26.4.1)
- Fixed: Change account on Minecraft 26.4 failed ("the session could not be changed"): the game's account services are now created the way 26.4 does
- New Piggyback emote (emote wheel, B): next to another Mistly player, pick it and they get a small popup to accept (Y) or decline (N). Accepted, every Mistly player around sees you on their back; walk with them, sneak to get down. Only drawn: the mod never moves you, so a server's anticheat sees normal walking. Minecraft 1.21.2 and later
- Change account: clearer messages when the launcher cannot give an account (no longer in the launcher, too many changes in a minute, session to renew), instead of always "sign in to it again"
- Change account: the offline accounts of the launcher are in the list too, next to the Microsoft ones, each with its type on the right
- Change account: the account you play with is easy to read again (it was light text on a light row), marked "Playing"; clearer text when the launcher has only one account

## 1.0.45
- Change account without restarting the game (Minecraft 26.1 and later, game started by the Mistly launcher): "Change account" above your head on the Mistly menu lists the Microsoft accounts of the launcher; pick one and you play with it, Mistly network and friends included
- Fixed: the Mistly conversations sometimes never loaded (in some modpacks, or with a slow connection): they no longer wait behind the rest of the Mistly network, and a mod that breaks one part of it (the outfit, the players around) no longer stops the friends from loading
- The conversations say "Signing in to the Mistly network…" while it signs in, instead of looking empty; opening them signs in right away instead of after the 20-second wait at startup
- Fixed: "No Mistly friends yet" was drawn over the title of the conversations
- Dev builds: each change to Mistly Client is published as a "dev-latest" pre-release, for the players who pick the Dev build channel for Mistly Client in the launcher

## 1.0.44
- Minecraft 1.7.10, 1.8.9 and 1.12.2: Mistly Client runs with OptiFine; a feature that OptiFine stops from working is turned off instead of crashing the game
- Minecraft 1.7.10, 1.8.9, 1.12.2, 1.14 and 1.15: the Christmas hat and the witch hat are in the wardrobe, and the other Mistly players see them
- Offline accounts linked to a Mist ID (id.mistly.cc) are on the Mistly network: their cosmetics show in game, on offline-mode servers too
- Fixed: with a mod that shows the title screen while the game loads (RRLS), the game could crash at startup ("Block models not yet initialized"): the player on the Mistly menu now waits until loading is done

## 1.0.43
- Fixed: the Mistly menu let a modpack's own menu through for good once it had come back three times, even long after (going back to the title screen later in the game): it now only gives way to a menu that comes back again and again within a moment

## 1.0.42
- Fixed: with some modpacks (SkyBlock Enhanced, or any pack with ForceCloseLoadingScreen) the game never left the "Loading Minecraft" screen and showed "Resource reload failed". The Mistly menu no longer fights a mod that keeps putting its own menu back: it lets it through
- A modpack's own main menu (SkyBlock Enhanced's…) now has the Mistly buttons, top left: Mistly settings, conversations (with the red dot), patch notes and wardrobe

## 1.0.41
- New hats: the Christmas hat and the witch hat, in the wardrobe (Right Shift > Wardrobe > Hats) and seen by the other Mistly players
- Your outfit now follows you: what you equip in the launcher is worn in game at once, and the other way round, wings, their colour and the Minime included. The Mistly site keeps it for your account, so it is the same on another PC (Microsoft account sign-in)
- The bunny ears are now a hat like the others: the launcher shows them too
- A cosmetic the Mistly team turns off is no longer shown on you or offered in the wardrobe; your choice comes back when it is turned on again

## 1.0.40
- Mistly conversations in game, as in Essential: the envelope under the cloud of the main menu, the Messages button of the pause menu, or R (Options > Controls > Mistly Client), opens your Mistly friends on the left (online, unread) and the conversation on the right, with the same messages as the launcher's Friends page. Write and send (or press Enter) without leaving the game; "Seen" stays under the last message your friend read, even after you wrote more; a red dot on the envelope and on Messages when a friend wrote and you have not read it yet. It needs the Mistly network, so a Microsoft account sign-in
- The Mistly menu now stays in modpacks that put their own main menu in place of the game's (such as SkyBlock Enhanced). Turn the Mistly menu off in the settings to get the modpack's menu back
- Fixed: the game showed its Discord status once the launcher was closed even with the launcher's Discord Rich Presence option off. A game not started by the Mistly launcher never shows one
- Friend notifications: R opens the conversation of the friend who wrote

## 1.0.39
- Mistly friends: a notification in game when a friend comes online (in game or in the launcher), writes to you, or asks to be your friend; two switches behind the Mistly network gear turn them off
- The early player cape's elytra has real feathered wings, in the cape's sunset colours with a gold edge, instead of flat blocks

## 1.0.38
- Clips now have sound: Minecraft's own by default (Discord and music stay out), the whole PC's, or none, chosen behind the clips' gear. Minecraft's sound alone needs Windows 10 (2004) or later; on Linux, the whole PC's sound comes from PulseAudio or PipeWire
- Fixed: Fabric modpacks with an older Fabric Loader (such as 0.15.10 on 1.20.1) failed to start with Mistly Client; the 1.16.5 to 1.20.6 jars now run on Fabric Loader 0.15.0 and later
- Servers now see the client as "Mistly Fabric" instead of "fabric" (also in F3)
- Fixed: the Leaderboard module left out the values servers write on the right of the sidebar (money, play time, ping) on Minecraft 1.20.3 and later
- Security: a server can no longer draw a fake Mistly badge in front of a name
- Security: official cape pictures are only downloaded from Mojang's texture server
- Security: answers and pictures from the network that are far too large are refused instead of filling the memory

## 1.0.37
- Fixed: zooming (C) crashed the game on Minecraft 1.16.5 to 1.21.1

## 1.0.36
- Minecraft 26.4 support

## 1.0.35
- Emotes are now seen by the other Mistly players around you, and theirs by you
- Minime: it can wear another player's skin, chosen by name in the wardrobe (Pets); the other Mistly players see it too
- Clips, like Medal (General settings): the game is recorded all the time and F8 saves the last seconds as a video in Videos/Mistly; length, quality and frame rate behind the gear. The video encoder is downloaded the first time; picture only, no sound
- Fixed: the Ping module showed nothing on 1.7.10 on servers that write names with colours or a rank
- HUD settings: three switches per line under the preview
- Wardrobe: your official Minecraft capes are loaded as the game starts; restart the game to see the new one
- Main menu: Realms stays on 26.2, where it runs

## 1.0.34
- Official capes: the wardrobe lists your Minecraft capes under the Mistly ones; the one you pick goes on your account when you join a world or a server, or quit the game
- Main menu: Mods replaces Realms (the NeoForge or Forge mod list, Mod Menu, or Mistly's own list)
- The bunny ears, the mist wings and the Minime are now seen by the other Mistly players
- Fixed: on some servers (CubeCraft), the wardrobe preview showed the cape and the head huge and stretched
- PvP settings: the preview is a picture taken in the game, a sword and a shield in hand and on fire; Low fire, Low shield and Short swords move it as they do in game
- HUD settings: the list scrolls; Shulker preview and TNT countdown are now in the HUD category
- Fixed: Auto GG said gg at the start of some CubeCraft games (Snowman Survival's introduction)
