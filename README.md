# CC: Furniture (Fabric 1.20.1, 1.20.4, 1.21.1 and NeoForge 1.21.1)

Kitchen furniture where every block works on its own and can be driven from a CC: Tweaked computer.
CC: Tweaked is optional. Without it the blocks still work, there are just no peripherals.

## Blocks

| Block | In game | Peripheral type |
|---|---|---|
| Stove | Works exactly like a furnace (smelting). | `stove` |
| Oven | Furnace GUI, bakes food (smoking recipes, 2x speed). | `oven` |
| Fridge | 27-slot storage. Hoppers work. A computer can lock it. | `fridge` |
| Dishwasher | 9 slots + water tank (a water bucket fills it, 4 cycles). A cycle takes 5 s and strips dye from leather armor and shulker boxes and patterns from banners. Right-click opens the GUI, which has a **Start** button. Also starts with sneak + empty hand, a redstone pulse, or a computer. | `dishwasher` |
| Kitchen Sink | 3D model: cabinet with doors, counter with a basin, faucet with hot/cold knobs and running water. Empty hand toggles the tap. With the tap on: bucket -> water bucket (infinite), bottle -> water bottle, and held dyed gear or banners are washed. | `kitchen_sink` |

| Microwave | 3D model. 5 slots. Click the **START button** on its front panel (or redstone / computer) to cook every food item inside with smoker recipes in 3 s. Click anywhere else to open it. | `microwave` |
| Coffee Maker | 3D model. Water bucket = water (4 brews), cocoa beans = coffee beans. Click the **brew button** on its head (or redstone / computer): 5 s, 2 cups. Right-click opens the GUI (water bucket, beans, finished cups, **Start**). | `coffee_maker` |
| Plate | 3D model. Right-click with food to place it, empty hand to eat it, sneak + empty hand to take it back. | `plate` |
| Coffee (item) | 3D mug from the coffee maker. Drink it for Speed II + Haste for 90 s. | - |

| Kitchen Hood | Decorative 3D hood. A screen on the front shows the in-game time (24h, blinking colon). | - |
| Toaster | 3D model, 2 slots. Right-click with a Bread Slice to load it or in its GUI. Press **Start** in the GUI, click the **lever** on the front (or redstone / computer) to toast; the Toast pops out after 5 s. | `toaster` |
| Bread Slice / Toast (items) | Craft 1 bread into 4 bread slices. Toasting them makes Toast, which fills more hunger. | - |

| Blender | 3D model with a glass jar that fills up. Right-click with fruit (apple, sweet berries, glow berries, melon slice; 4 max) or put it in through the GUI. Press **Start** in the GUI, click the **button** on the base (or redstone / computer): 3 s, every 2 fruits make 1 Smoothie. | `blender` |
| Waffle Maker | 3D model with a hinged lid. Right-click with wheat (2 max) or eggs (2 max) to load it, or right-click with anything else to open the GUI (wheat on the top row, eggs on the bottom, **Start** button). The **button** on the front, redstone or a computer also start it: the lid closes, 6 s later each wheat + egg pair pops out as a Waffle. | `waffle_maker` |
| Kitchen Counter | 3D base unit with a drawer, two doors and a granite top (full height, flush with the stove and dishwasher). 9 slots. Hoppers work. | `kitchen_counter` |
| Kitchen Cabinet | 3D wall cabinet with double doors, 12 px deep so it sits flush against the wall. 18 slots. Hoppers work. | `kitchen_cabinet` |
| Smoothie / Waffle (items) | Smoothie is a drink (Regeneration for 5 s). Waffle fills 5 hunger. | - |

The Dishwasher also has a **START button** on its front panel now (the sneak shortcut still works).

All blocks face the player when placed and are crafted from iron ingots plus a vanilla machine (see `data/cc_furniture/recipes`).

## Machine GUIs

The Blender, Coffee Maker, Toaster, Waffle Maker, Dishwasher and Washing Machine open a GUI on right-click, with a **Start**
button, a progress bar and a line saying why the machine can't start (for example "Add water").
Smoothies and toast still pop out of the machine. The Dishwasher and Washing Machine take water from a bucket
used on the block.

## Air Conditioning and Heating

The **Air Conditioner**, **Heater** and **Thermostat** hang on walls.

- On their own, right-click an air conditioner or heater to switch it on or off (cools to 20°C / heats to 23°C).
- **GUI:** right-click the thermostat anywhere except its three buttons. The GUI shows a screen with the room
  temperature (blue when cold, cyan, green around 21 °C, yellow, red when hot), the set temperature and linked
  units, **-** / **+** buttons, and **Off / Cool / Heat / Auto** buttons. The buttons on the block still work.
- **Linking:** with the **Link Tool**, right-click the thermostat, then each unit (8 units within 16 blocks by default, see Config below). Right-click a linked unit again to unlink it.
- **Thermostat buttons:** left lowers the temperature, right raises it (10-32°C), middle cycles
  Off / Cool / Heat / Auto. The screen shows the room temperature, the set temperature and the mode.

**Tough As Nails** (optional): within 8 blocks (5 up or down) of a running unit your temperature moves towards the
set value: below 18°C is cold, 18-25°C neutral, above 25°C warm. Coolers only cool and heaters only heat.
The range is not blocked by walls. TAN changes temperature gradually, and its thermometer does not show the effect.

With CC: Tweaked, put a computer (or a full-block wired modem) against the thermostat:

```lua
local t = peripheral.find("thermostat")
t.setMode("cool")              -- "off", "cool", "heat", "auto"
t.setTargetTemperature(19)     -- applies to every linked unit
t.getTemperature(); t.getTargetTemperature(); t.getMode()
t.getUnits()                   -- {[1] = {type, on, target, x, y, z}, ...}
```

## Vending Machine

A two-block machine that sells items for items. Whoever places it owns it.

| Action | What happens |
|---|---|
| Right-click | Opens the shop: each product with its price, stock and a **Buy** button (one item per click). |
| Sneak + right-click (owner only) | Opens **Restock & Prices**. |

In **Restock & Prices**:
- Each of the 9 columns is one product (up to 3 stacks of the same item).
- To set a price, click the slot under a column while holding the currency item (it isn't used up), then adjust
  the amount (1-999) with the buttons. **Off** takes the product off sale. Products without a price can't be bought.
- Putting a different item in a column clears its price.
- Payments collect in the **Earnings** row. A sale is refused if the payment won't fit there, so empty it now and then.

Only the owner (or an operator in creative) can break it. It resists explosions, can't be pushed by pistons,
and hoppers can't take from it.

With CC: Tweaked it is a read-only `vending_machine` peripheral:

```lua
local v = peripheral.find("vending_machine")
v.getProducts()   -- {[1] = {name, displayName, stock, price, currency}, ...}
```

## Block Previews
![Blocks](https://raw.githubusercontent.com/Browndog7912/CC-Furniture/refs/heads/main/assets/123c7891-71ba-49ca-830c-f01e28c09b6f.png)
![Blocks](https://raw.githubusercontent.com/Browndog7912/CC-Furniture/refs/heads/main/assets/8b212288-9a95-4a4b-8c14-048715264528.png)
![Blocks](https://raw.githubusercontent.com/Browndog7912/CC-Furniture/refs/heads/main/assets/model_preview.png)


## Lua API

```lua
local stove = peripheral.find("stove")   -- also "oven"
stove.isLit(); stove.getBurnTime(); stove.getCookTime(); stove.getCookTimeTotal(); stove.getProgress()
stove.getInput(); stove.getFuel(); stove.getOutput()   -- {name, displayName, count, maxCount} or nil
stove.size(); stove.list(); stove.getItemDetail(slot); stove.isOutputFull(); stove.isFuel()

local fridge = peripheral.find("fridge")
fridge.size(); fridge.list(); fridge.getItemDetail(slot); fridge.getItemCount()
fridge.getFreeSlots(); fridge.isFull(); fridge.isEmpty(); fridge.setLocked(true); fridge.isLocked()

local dw = peripheral.find("dishwasher")
dw.start(); dw.stop(); dw.isRunning(); dw.getProgress()   -- progress 0..1
dw.getWater(); dw.getMaxWater(); dw.size(); dw.list(); dw.getItemDetail(slot)

local sink = peripheral.find("kitchen_sink")
sink.setTap(true); sink.toggleTap(); sink.isTapOn(); sink.getWaterUsed(); sink.resetWaterUsed()   -- millilitres
```

```lua
local mw = peripheral.find("microwave")
mw.start(); mw.stop(); mw.isRunning(); mw.getProgress(); mw.size(); mw.list(); mw.getItemDetail(slot)

local cm = peripheral.find("coffee_maker")
cm.brew(); cm.isBrewing(); cm.getProgress(); cm.getWater(); cm.getBeans(); cm.getCups(); cm.getMaxCups(); cm.dispenseCup()

local plate = peripheral.find("plate")
plate.isEmpty(); plate.getItem(); plate.clear()
```

```lua
local t = peripheral.find("toaster")
t.start(); t.stop(); t.isToasting(); t.getProgress(); t.size(); t.list(); t.getItemDetail(slot)
```

```lua
local b = peripheral.find("blender")
b.start(); b.stop(); b.isRunning(); b.getProgress(); b.size(); b.list(); b.getItemDetail(slot)

local w = peripheral.find("waffle_maker")   -- slots 1-2 wheat, 3-4 eggs
w.start(); w.stop(); w.isCooking(); w.getProgress(); w.getBatches(); w.size(); w.list(); w.getItemDetail(slot)
```

```lua
local c = peripheral.find("kitchen_cabinet")   -- also "kitchen_counter"
c.size(); c.list(); c.getItemDetail(slot); c.getItemCount(); c.isEmpty()
```

## Alarm clock
A small clock that shows the time on its face. Right-click it to open its settings:
- **Show time from:** *In-game time* (Minecraft's 24000-tick day, tick 0 = 06:00) or *Server time* (the real-world
  local time of the machine running the server; in single player that is your own clock).
- **Format:** 12-hour (with AM/PM) or 24-hour.

The **Kitchen Hood** has the same settings: right-click it to open them (it shows the time on its screen).
The chosen buttons are greyed out. Settings are stored per clock and shared by everyone who looks at it.
The server's time zone is sent to clients, so server time shows the server's local time, not the player's.

## Water and cookware

Eight small 3D blocks that work together. Water is measured in mL. With **Tough As Nails** installed, only
*purified* water is safe to drink (boiled in a kettle or pot, or filtered by the purifier) and a plain water bottle
counts as unpurified. Without it all water counts as safe.

| Block | What it does | ID |
|---|---|---|
| Water Tap | Wall mounted. Empty hand turns it on or off. While on it pours unpurified water (100 mL every half second) into the water container **directly below it** (kettle, pot, mug, purifier...), and fills an empty bucket or glass bottle. | `water_tap` |
| Water Purifier | Holds 4 L unpurified + 4 L purified. Filters 250 mL per second, and pours the purified water into the container directly below it (stack it on a cooler). Buckets and bottles go in or out by hand; an empty hand shows what is inside. | `water_purifier` |
| Water Cooler | 12 L reservoir (purified water only with Tough As Nails). Empty hand: drink 250 mL (restores thirst). Sneak + empty hand: see the level. Fills buckets, glass bottles and the reusable bottle. | `water_cooler` |
| Kettle | 1 L. On a lit stove, grill or campfire it boils in 6 s, which purifies the water. Fill and empty it with buckets and bottles. | `kettle` |
| Cooking Pot | 2 L. Boils water in 10 s (purifies it). With 1 red + 1 brown mushroom or 3 beetroots added it cooks 2 servings of Mushroom Stew or Beetroot Soup (500 mL water, 10 s), which you ladle into vanilla bowls. | `cooking_pot` |
| Frying Pan | Right-click with one raw food a smoker can cook (meat, fish, potato); on a lit stove it fries it. Empty hand takes the food out. | `frying_pan` |
| Mug | 250 mL of water, or pour a Coffee into it. Empty hand drinks it. | `mug` |
| Bowl | Right-click with food to put it in, empty hand to eat it, sneak + empty hand to take it back (like the Plate). | `bowl` |

Flow: *Tap -> Purifier -> Cooler* when stacked straight down, or *Tap -> Kettle/Pot/Mug*. Cookware only heats
when it stands directly on a lit Stove, Grill or Campfire.

## Config
`config/cc_furniture.properties` is created on first start. Restart after editing it.

| Key | Default | Range | Meaning |
|---|---|---|---|
| `thermostat_max_distance` | 16 | 1 - 10000 | Furthest an air conditioner or heater can be from its thermostat (blocks). |
| `thermostat_max_units` | 8 | 1 - 512 | Most units one thermostat can control. Units already linked stay linked if you lower it. |
| `kitchen_max_screens` | 16 | 1 - 256 | Most kitchen screens per restaurant server. |
| `restaurant_max_tables` | 99 | 1 - 999 | Most tables per restaurant server. |

Out-of-range values are clamped. The server (or single-player world) reads the file, so clients don't need it.

## Building

Use JDK 21 and Gradle 8.10.2. One build makes one jar; pick it with `-Ptarget`:

| Target | Jar ends up in |
|---|---|
| `1.20.1-fabric` | `build/1.20.1-fabric/libs/` |
| `1.20.4-fabric` (default) | `build/1.20.4-fabric/libs/` |
| `1.21.1-fabric` | `build/1.21.1-fabric/libs/` |
| `1.21.1-neoforge` | `build/1.21.1-neoforge/libs/` |

```
gradle build -Ptarget=1.21.1-neoforge
```

Versions of Minecraft, the loaders and CC: Tweaked for each target are in `versions/`.

## Code layout

| Folder | What is in it |
|---|---|
| `common/` | Almost all of the mod: blocks, items, screens, peripherals, assets and data. |
| `fabric/` | Fabric entry points and the Fabric side of `platform/`. |
| `neoforge/` | NeoForge entry points and the NeoForge side of `platform/`. |

Code that differs between versions is marked with `//#if MC >= 12100` ... `//#else` ... `//#endif`
(see `gradle/preprocess.gradle`, which also lists a few renames it applies on its own). Data files are written in
the 1.20 format and converted for 1.21 by `gradle/data-format.gradle`. New block entities extend `ModBlockEntity`
or `SimpleContainerBlockEntity` and override `writeData` / `readData`.

`python3 tools/gen_assets.py` regenerates all textures, models, blockstates, recipes, loot tables and lang
(needs Pillow). Edit the script to change the look or recipes.

## Notes
- Because these peripherals are custom `IPeripheral`s, CC's generic `inventory` methods (`pushItems`/`pullItems`)
  are not available on them. Use hoppers or pipes to move items in and out.

## Food, drinks and dining furniture

- **Food:** Pancakes, Popcorn, Ice Cream, Pasta, Meatball Pasta, Donut, Dango, Brownie, Hot Dog, Taco.
- **Drinks:** Lemonade, Milkshake, Soda Drink (drinkable even when full).
- **Furniture:** Booth Seat (right-click with an empty hand to sit), Front Desk, Snack Counter (9 slots), Dining Table, Coffee Table.

## Restaurant system

Seven blocks: the **Restaurant Server**, the **Kitchen Order Screen** (wall mounted), the **Table Screen** (the customers' tablet), the **Self-Service Ordering Tablet** the **POS Order Terminal** the **Table Marker** (a table without a screen) and the **Restaurant Menu Board** (wall mounted).

**Setting up (owner)**
1. Place the Restaurant Server; you become its owner (only you, or a creative op, can break it).
2. Right-click it to open the settings.
3. Click a cell with a food item on your cursor to add a dish (the item isn't used up). There are 96 dishes over 8 pages (use the page arrows). Pick a cell, then use -10 / -1 / +1 / +10 for the price, Type to cycle the category (Entree, Drinks, Sides, Dessert) and Remove to clear it. Click the Currency slot with an item to change what customers pay in (emerald by default). Collect takes the earnings. New pick rerolls today's pick.
4. With the **Link Tool**, right-click the server, then each Kitchen Order Screen and Table Screen. Tables get the lowest free number. Right-click a linked one again to unlink it.

**Customers** (right-click a table screen): click a food card and answer the "Order this?" box to add it to the basket. The tabs sort and filter (Recommended puts today's pick first, Price sorts by price, then the four categories, and Order List shows the basket; click a food there to remove one, right-click a card to remove one too). Today's pick is a random dish from the menu, chosen again every in-game day; you can click it to order it. Checkout opens the "Check out now?" box, then pays from the inventory into the server's earnings. Staff calls a member of staff (a bell rings at the kitchen screens), Watch plate shows the progress of the table's orders. Limits: 9 of one dish, 6 different dishes per order, 3 open orders per table. The owner can also set the most items in one order (1 to 54, default 54) with - and + at the top of the server settings (Shift steps by 10). The food is not delivered automatically; staff carry it over.

**Self-Service Ordering Tablet** and **POS Order Terminal**: link them with the Link Tool like a table screen (they take no table number). On the tablet, customers add food to a cart, choose a table or Pickup in the Check Out box and pay from their inventory. Pickup orders get an order number and a message when ready. Up to 3 open pickup orders per customer. On the POS terminal, staff choose a table or Pickup with < and >, then press Charge. The payment comes from the inventory of whoever presses it, so take the customer's money first. Anyone can use a POS terminal. A restaurant can have 24 takeaway orders open.

**Table Marker**: link it with the Link Tool like a table screen. It gets a table number, shown on both sides, which the tablet and the POS terminal can order for.

**Restaurant Menu Board**: place boards side by side and above each other and they join into one large board. Link any one of them with the Link Tool. It lists every dish with its price, by category; if they don't fit, the pages turn every 5 seconds. A board can be up to 8 wide and 6 high.

**Staff** (right-click a Kitchen Order Screen): each ticket shows the table, its age, the dishes, and one button: Start, then Ready, then Serve (which removes the ticket). Staff calls show at the top, with a Clear button.

**Computercraft**
- Takeaway orders have `table` 0.
- `restaurant_server`: `getOrders()`, `getOrderCount()`, `setStatus(id, "cooking"|"ready"|"served")`, `getMenu()`, `getTodaysPick()`, `rerollTodaysPick()`, `getCurrency()`, `getEarnings()`, `getTables()`, `getStaffCalls()`, `clearStaffCalls()`
- `kitchen_screen`: `isLinked()`, `getOrders()`, `getOrderCount()`, `setStatus(...)`, `getStaffCalls()`, `clearStaffCalls()`
- `table_screen`: `isLinked()`, `getTable()`, `getStatus()` ("unlinked", "idle", "waiting", "cooking", "ready")

**Config**: `kitchen_max_distance` (default 48, up to 10000) is the furthest a kitchen screen or table can be from its server. See Config for the screen and table limits.

## Hotel system

Blocks: **Hotel Server**, **Check-in Kiosk**, **Check-in POS Terminal**, **Hotel Door**. Items: **Room Card**, **Wrench**.

**Setting up (owner)**
1. Place the Hotel Server; you become the owner. Right-click it to set the price per night, the currency (click the slot with an item), the most nights per stay, who may use the POS terminal (only you by default) and to collect the earnings.
2. Place the doors **from the hallway side**: a door always opens from inside the room, which is the far side from where you stood.
3. With the **Link Tool**, right-click the server, then each desk and door. Click a linked one again to unlink it. A newly linked door gets the next room number, starting at 101.
4. To change a number, right-click the door with the **Wrench**. Doors with the same number belong to one room.

**Guests** use the Check-in Kiosk: choose a room and nights, pay from their inventory and get a Room Card. Right-click the door with the card. One night is 20 minutes of play; when the stay ends the card stops working. The kiosk also lets a guest check out early or get a new card. One kiosk room per guest.

**Staff** use the Check-in POS Terminal: pick a free room and nights and press Charge. The payment comes from your own inventory (take the guest's money first) and you get the card to hand over. Pick a taken room to check it out or make another card.

**Config:** `hotel_max_distance` (default 128) is the furthest a desk or door can be from its server. The server's area must be loaded for cards to work.

## Smart home

Not including the restaurant system or the vending machine.

- **SmartHome Server**: the computer of the smart home. Place it (you become the owner; only you can break it) and right-click it for the settings: the linked devices with the room each is in, guest access, two automations (Morning at dawn, Night at dusk) and the scenes (All off, Good morning, Good night).
- **Smart Home Link** (tool): use it on the server to select it, then use it on devices and HomeViews to link them. Use it on a linked device again to unlink it. Sneak + use in the air forgets the selected server.
- **Devices**: desk lamp, floor lamp, fan, ceiling fan, blinds, air conditioner, heater, thermostat, dishwasher, washing machine, microwave, coffee maker, toaster, blender, waffle maker. Machines can be started (not stopped); a unit that is linked to a thermostat has to be controlled through the thermostat.
- **HomeView** (wall and stand versions): a touch screen. Link it to the server, then right-click it for the time, room tabs, a tile for each device (tap to switch it), the scenes and a summary. Guests can use it unless the owner turns guest access off.
- **Computercraft**: `smarthome_server` has `getDevices()`, `setPower(n, on)`, `toggle(n)`, `setRoom(n, room)`, `runScene(name)`, and getters and setters for guest access and the two automations.
- **Config**: `smarthome_max_distance` (default 64, up to 10000) and `smarthome_max_devices` (default 32, up to 512).

### Smart lights

- **Smart Ceiling Light** and **Smart Wall Light**: right-click toggles, sneak + right-click cycles brightness (1-4, light level 3/7/11/15), right-click with any dye sets the colour (dye is not used up).
- Link them to a SmartHome Server with the Smart Home Link like any other device. They then appear in the HomeView: click a light tile to toggle, right-click it for brightness, shift-click for colour. Scenes (Night, All off) turn the lights off.
- Computers: `getDevices()` lists `brightness` and `color` for lights; `setBrightness(number, 1..4)` and `setColor(number, "light_blue")` control them, `setPower` turns them on/off.

### HomeView settings, thermostats and names

- **Settings:** the button in the top right of the HomeView opens a menu for that screen: time source (in-game or server time), 12 / 24 hour, and one of 8 wallpapers. The block's own screen shows the same time and wallpaper.
- **Thermostats:** click a thermostat tile for target temperature (- / +) and mode (Off / Cool / Heat / Auto). Right-click the tile to switch it on / off.
- **Names:** click the pencil on a tile to give the device a display name (up to 16 characters; blank = default). Names are shared by every HomeView and the server settings GUI.
- **Computers:** `getDevices()` also returns `name` (and `target`, `mode` for thermostats); new `setName(number, name)`, `setTarget(number, celsius)`, `setMode(number, "off"|"cool"|"heat"|"auto")`.

### HomeView widgets

- **Built-in widgets:** a Clock tile (time, day number, which clock it uses) and a Weather tile (clear / rain / thunderstorm, day or night). Both can be switched off in the HomeView's settings menu.
- **Computer widgets:** a computer next to (or wired to) the SmartHome Server can add its own tiles. They appear on every HomeView linked to that server, are saved with the server, and follow the server's guest-access rule.
  - `addSwitch(id, label [, room [, state]])`, `addButton(id, label [, room])`, `addSlider(id, label, min, max [, step [, unit [, room]]])`, `addMedia(id, label [, room])`. Adding an id again updates its definition and keeps its state.
  - `setWidgetState(id, on)` (switch on/off, media playing), `setWidgetValue(id, n)` (slider value, media volume 0-100), `setMedia(id, {title=, artist=, playing=, volume=})`, `setWidgetLabel`, `setWidgetRoom`, `removeWidget(id)`, `clearWidgets()`, `getWidgets()`.
  - When someone uses a widget the computer gets `os.pullEvent("smarthome_widget")` = name, id, action, value. Actions: `toggle` (new state), `press`, `value` (number), `playpause` (playing), `previous`, `next`, `volume` (0-100). Switches, sliders and media play/volume update by themselves; the computer reacts and can correct them.
  - On a HomeView: click a switch or button; click a slider or media tile to open its panel (right-click a media tile for play / pause). Ids are up to 24 characters (letters, digits, `_ - .`), labels 16, at most 30 widgets.

```lua
local hs = peripheral.find("smarthome_server")
hs.addSlider("vol", "Volume", 0, 100, 5, "%")
hs.addSwitch("alarm", "Alarm")
while true do
  local _, _, id, action, value = os.pullEvent("smarthome_widget")
  print(id, action, value)
end
```

### Hiding tiles and naming rooms

- **Hide / Show:** press the four-squares button on a HomeView. Each device and computer widget tile has a **Hide** button; hidden tiles appear dimmed with **Show**. The choice belongs to that HomeView block. Hidden devices are still linked, still counted in the summary, and still part of scenes and rules.
- **Room names:** in the SmartHome Server GUI press **View** until **Rooms**, then click a name (or **Rename**). Up to 16 characters; **Default** restores the original. The names show on every HomeView.
- **Adding rooms:** in the same list, **New room** adds one (up to 8 extra). **Delete** removes an added room and moves what was in it to "No room". Computers use `addRoom([name])` and `removeRoom(room)`.
- **Computers:** `setRoomName(room, name)` and `getRoomNames()`. `setRoom` and the widget functions accept a room's id or its custom name; `getDevices()` still returns ids.
- If the room tabs don't fit, use the arrows or the mouse wheel over them.

### Rearranging the HomeView

- Press the four-squares button in the HomeView's header to enter edit mode (press it again to leave). Click a tile to pick it up (gold frame), then click another tile to swap places, on this page or another (use the page arrows or room tabs). **Move to end** puts the picked tile last, **Cancel** puts it down.
- Clock, weather, devices and computer widgets can all be moved. The layout belongs to that HomeView block, so each screen can have its own; new devices and widgets are added at the end.

### Light circuits

- **Light Circuits Connector** (tool: glowstone dust over redstone between two copper ingots, iron ingot below). Use it on a smart light to pick it, then on other smart lights to wire them to it. Use it on the picked light again to finish.
- The lights of a circuit share on / off, brightness and colour, whether you switch one by hand, dye it, or control it from a HomeView, scene, rule or computer.
- The Smart Home shows a circuit as **one device**. Link any one of its lights to the server; other lights of the circuit that were already linked are folded into it.
- **Disconnect:** sneak + use the connector on a light, or use it on a light of the circuit you are wiring. Breaking a light also disconnects it.
- Up to 64 lights, each added within 32 blocks of the picked light. Only Smart Ceiling Lights and Smart Wall Lights can be wired.
- Circuits replace light groups. Groups from older worlds are dropped.

### Renaming (server GUI)

- In the SmartHome Server GUI, **click a device's name** to rename it (the new name shows on every HomeView). Leave it blank or press Default for the default name.

### Smart Switch, Smart Button, Motion Sensor, Smart Dimmer

Small wall blocks (place on the side of a solid block). Link them to a SmartHome Server with the Smart Home Link like other devices; they can then be shown on the HomeViews.

- **Hidden at first:** these four don't get a HomeView tile until you show them (see below). Their rules and computer events work either way.
- **Smart Switch:** right-click flips it. Redstone power 15 while on.
- **Smart Button:** right-click presses it for one second. Redstone pulse.
- **Motion Sensor:** sees living things up to about 6 blocks in front of it and stays active 5 seconds after the last one. Redstone power while active. Read-only on the HomeView.
- **Smart Dimmer:** levels 0-4. Right-click: next level, sneak + right-click: previous. Redstone 0 / 4 / 8 / 11 / 15.
- **Rules:** in the server GUI open the **Rules** list (View button, top right) and click the `-> target` button of a source to cycle what it controls: nothing, or any switchable device. Switch and motion sensor turn the target on and off, a button toggles it, a dimmer turns it off at 0 and on at levels 1-4 (setting a smart light's brightness). Clear removes the rule. Sources are not part of scenes.
- **Computers:** `setBinding(source, "none" | "device", number)`; `getDevices()` lists each source's `target` (and a dimmer's `level`); event `smarthome_device` = name, number, type, action, value with actions `toggle`, `press`, `motion` and `level`.

### HomeView apps

Press the **grid button** at the top of a HomeView (next to the edit button) for its apps.

- **Clock:** choose the face shown on the HomeView block's screen: **Digital**, **Analog**, **Flip** clock or **Weather**. It follows the view's time source and 12 / 24 hour settings.
- **Calculator:** click the keys or type. It works left to right, like a pocket calculator. Each player has their own, and it clears when the screen closes.
- **Timer & Alarm:** a countdown up to 99:59 and a daily alarm. They ring for 30 seconds, or until anybody presses **Stop**, and keep running with the screen closed. The block has to be in a loaded area to ring.
- **Notes:** eight short notes (40 characters) kept on that HomeView. Everyone who can open it can read them.

Faces, timers, alarms and notes belong to the one HomeView. Changing them needs the same access as controlling the home.

### Smart Doors

Link either door to the SmartHome Server with the Smart Home Link (click either half).

- **Smart Door:** works by hand and redstone like a wooden door. On a HomeView, click its tile to open or close it.
- **Locked Smart Door:** placed locked. While locked, hands and redstone can't open it. On a HomeView, **click** locks or unlocks it and **right-click** opens or closes it (even while locked, to let someone in). Locking closes it. It can still be broken like an iron door.
- **All Off** and **Night** close both kinds and lock the locked one. A rule (switch, button or motion sensor) can open either.

**Side by side:** doors of the same kind that touch and face the same way are one device to the smart home (up to 8). Link any one of them; they open, close and lock together. By hand, each still opens on its own.

### Door Keys and Keycards

Only the Locked Smart Door's owner (whoever placed it, or an operator) can hand these out. A door placed before this update has no owner: unlock it from a HomeView, then use your blank key or card on it to claim it.

- **Door Key:** use a blank key on the door to cut it. A cut key locks and unlocks that door.
- **Keycard:** use it on your door once to add it. After that it opens the door, which closes and locks again after 4 seconds. One card can be added to many doors.
- **Cancel:** use the Link Tool on the door to cancel all its keys and cards.
- Crafting a key or card by itself wipes it.

### Smart Camera Doorbell

Place it beside a door and link it. Right-click rings it: every HomeView of that home chimes and, for 10 seconds, shows a banner that opens the doorbell's camera. Click its tile (or use the Cameras app) to look at any time. It has the same range limit as the Smart Camera.

As a rule source it can toggle a light or a plain Smart Door, but never a Locked Smart Door. Computers get a `smarthome_device` event with action `ring`, and `setLocked(number, locked)` locks or unlocks a door.

### Smart TV Remote

- **Pair:** right-click a CC: Tweaked computer (or turtle), or your SmartHome Server. It can hold one of each; the *Computer / Home* button switches.
- **Right-click:** shows all the buttons (the keyboard works there too).
- **Sneak + right-click, or right-click from the off hand:** keyboard mode on/off. No GUI; your real keys press the buttons while you hold the remote.
- It works within the smart home distance limit, in the same dimension.

| Button | Keyboard | Computer gets | Smart home |
|---|---|---|---|
| Up / Down | Arrows | `keys.up` / `keys.down` | Previous / next device |
| Left / Right | Arrows | `keys.left` / `keys.right` | Off / on; light brightness; thermostat temperature |
| Click | Enter | `keys.enter` | Toggle; open a camera |
| Back | Backspace | `keys.backspace` | Previous room |
| Home | Shift | `keys.leftShift` | First device |
| Pause | Tab | `keys.tab` | Switch off / close |
| Settings | numpad * | `keys.numPadMultiply` and a `*` char | Light colour; lock door; thermostat mode |

### Fridge

The fridge is two blocks tall and opens from either half. Computers and hoppers connect to the bottom half. A fridge placed in an older version keeps its items and grows once the block above it is air.

### Achievements

The mod has its own tab on the Advancements screen (default key L).

### Smart Computer Peripheral

Makes a CC: Tweaked computer a smart home device. Place the block next to a computer (or join them with wired modems), run a program, and link the block with the Smart Home Link.

```lua
local device = peripheral.find("smart_peripheral")
device.makeSwitch("Reactor")
device.setIcon("minecraft:furnace")
while true do
  local _, name, action, value = os.pullEvent("smart_peripheral")
  print(action, value)
  if action == "toggle" then redstone.setOutput("back", value) end
end
```

- **Kinds:** `makeSwitch(label, state)`, `makeButton(label)`, `makeSlider(label, min, max, step, unit)`, `makeMedia(label)`. A new block is a switch.
- **Look:** `setIcon(name)` takes any item or block id; `setLabel(label)` (a name typed in the SmartHome replaces it).
- **State:** `setState(on)`, `setValue(n)`, `setMedia({title=, artist=, playing=, volume=})`, `getDevice()`.
- **Event** `smart_peripheral` = name, action, value: `toggle`, `press`, `value`, `playpause`, `previous`, `next`, `volume`.
- As a device it has a room, can be targeted by rules, and follows scenes: All Off and Night turn a switch off and pause media. Buttons and sliders are not changed by scenes.

### Smart Camera

Place it on the side of a solid block, facing what you want to watch, and link it to the SmartHome Server with the Smart Home Link.

- **Watch:** click the camera's tile on a HomeView, or open the **Cameras** app. Drag or use the arrow keys to look around; A / D or the on-screen arrows change camera; Esc closes. Taking damage closes it too.
- **Off / on:** right-click the camera, or right-click its tile. A rule can also switch it. Scenes leave cameras alone.
- **Range:** the view is live, so it only works while the camera is within your render distance. Further away it shows **No signal**.
- Watching needs the same access as controlling the home.

### Server GUI: widgets

The server GUI's **View** button now cycles Devices, Widgets, Rules and Rooms. Widgets lists what computers added: click a name to rename it, the room button cycles its room, Remove deletes it.
