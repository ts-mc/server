# In-game design system

The player interface uses inventory menus, item names and lore, chat, NPCs and holograms. Follow the nearest existing menu in `plugins/DeluxeMenus/gui_menus` for slot layout, material choices and the menu plugin's text formatting.

Give each action a short name and use lore to explain the command, destination or reward. Keep player and staff actions distinguishable. Reuse existing rank display conventions and preserve permission groups when editing presentation.

For seasonal UI the documented colors are #B3000C and #E40010 for reds, #D8D8D8 for neutral text and #1FD537 and #00B32C for greens. Follow the formatting syntax accepted by the target plugin. Check long labels, lore wrapping and navigation on Java and Bedrock clients.
