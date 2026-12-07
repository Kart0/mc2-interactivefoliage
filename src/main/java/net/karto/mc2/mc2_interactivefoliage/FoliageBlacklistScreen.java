package net.karto.mc2.mc2_interactivefoliage;

import net.karto.mc2.mc2_interactivefoliage.gpu.GpuFoliageRenderer;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * The player's blacklist: a line per block, block tag or block state, each with what it takes away -- the interaction,
 * the animation, or both. The blocks the mod takes out of Sway itself come first, fixed. Saved as the screen closes;
 * see FoliageBlacklist for what each line does.
 */
public class FoliageBlacklistScreen extends Screen {

	private static final int ROW_HEIGHT = 24;
	private static final int BOX_WIDTH = 180;
	private static final int MODE_WIDTH = 110;
	private static final int REMOVE_WIDTH = 20;
	private static final int GAP = 4;
	private static final int ROW_WIDTH = BOX_WIDTH + GAP + MODE_WIDTH + GAP + REMOVE_WIDTH;
	/** Where the list starts, under the title and the line explaining what to write. */
	private static final int LIST_TOP = 48;
	/** Room left under the list for the done button. */
	private static final int LIST_BOTTOM_MARGIN = 36;
	/** Long enough for a block state with several properties. */
	private static final int MAX_LENGTH = 256;

	private static final int TEXT_COLOR = 0xFFE0E0E0;
	private static final int UNKNOWN_COLOR = 0xFFFF5555;
	private static final int HINT_COLOR = 0xFFA0A0A0;

	private final Screen parent;
	/** The fixed lines first, then the player's, in the order shown. */
	private final List<Row> rows = new ArrayList<>();
	private Button addButton;
	/** How far the list is scrolled down, in pixels. */
	private int scroll;
	/** Whether the saved lines are read already: built again with the window, the screen keeps what was typed. */
	private boolean loaded;

	/** A line of the list: its text box, its mode button, and its remove button, which a fixed line has none of. */
	private final class Row {
		final EditBox box;
		final CycleButton<FoliageBlacklist.Mode> mode;
		final Button remove;

		Row(String text, FoliageBlacklist.Mode initial, boolean fixed) {
			box = new EditBox(font, 0, 0, BOX_WIDTH, 20, Component.translatable("config.mc2_interactivefoliage.blacklist.block"));
			box.setMaxLength(MAX_LENGTH);
			box.setValue(text);
			box.setHint(Component.translatable("config.mc2_interactivefoliage.blacklist.hint"));
			box.setResponder(value -> colour());
			colour();
			mode = CycleButton.<FoliageBlacklist.Mode>builder(m -> Component.translatable(m.translationKey())
							//? >1.21.1 {
							, initial
							//?}
					)
					.withValues(FoliageBlacklist.Mode.values())
					//? <=1.21.1 {
					/*.withInitialValue(initial)
					*///?}
					.withTooltip(m -> Tooltip.create(Component.translatable(m.translationKey() + ".tooltip")))
					.displayOnlyValue()
					.create(0, 0, MODE_WIDTH, 20, Component.translatable("config.mc2_interactivefoliage.blacklist.mode"));
			if (fixed) {
				box.setEditable(false);
				mode.active = false;
				Tooltip builtIn = Tooltip.create(Component.translatable("config.mc2_interactivefoliage.blacklist.fixed"));
				box.setTooltip(builtIn);
				mode.setTooltip(builtIn);
				remove = null;
			} else {
				remove = Button.builder(Component.literal("✕"), button -> removeRow(this))
						.size(REMOVE_WIDTH, 20)
						.tooltip(Tooltip.create(Component.translatable("config.mc2_interactivefoliage.blacklist.remove")))
						.build();
			}
		}

		/** Red while the text names nothing this game has, so a typo shows. */
		void colour() {
			box.setTextColor(FoliageBlacklist.check(box.getValue()) == FoliageBlacklist.Check.UNKNOWN
					? UNKNOWN_COLOR : TEXT_COLOR);
		}

		void add() {
			addRenderableWidget(box);
			addRenderableWidget(mode);
			if (remove != null) {
				addRenderableWidget(remove);
			}
		}

		void place(int left, int y, boolean shown) {
			box.setX(left);
			box.setY(y);
			box.visible = shown;
			mode.setX(left + BOX_WIDTH + GAP);
			mode.setY(y);
			mode.visible = shown;
			if (remove != null) {
				remove.setX(left + BOX_WIDTH + GAP + MODE_WIDTH + GAP);
				remove.setY(y);
				remove.visible = shown;
			}
		}

		boolean fixed() {
			return remove == null;
		}
	}

	public FoliageBlacklistScreen(Screen parent) {
		super(Component.translatable("config.mc2_interactivefoliage.blacklist.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		List<FoliageBlacklist.Entry> typed = loaded ? entries(true) : FoliageSettings.blacklist();
		loaded = true;
		rows.clear();
		for (String id : SwayRemovals.ids()) {
			Row row = new Row(id, FoliageBlacklist.Mode.DISABLED, true);
			row.add();
			rows.add(row);
		}
		for (FoliageBlacklist.Entry entry : typed) {
			Row row = new Row(entry.block, entry.mode, false);
			row.add();
			rows.add(row);
		}
		addButton = Button.builder(Component.literal("+"), button -> addRow())
				.size(REMOVE_WIDTH, 20)
				.tooltip(Tooltip.create(Component.translatable("config.mc2_interactivefoliage.blacklist.add")))
				.build();
		addRenderableWidget(addButton);
		addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
				.bounds(this.width / 2 - 100, this.height - 28, 200, 20)
				.build());
		layout();
	}

	private int listBottom() {
		return this.height - LIST_BOTTOM_MARGIN;
	}

	/** How far the list can scroll: its rows and the add button, less the room it has. */
	private int maxScroll() {
		int content = (rows.size() + 1) * ROW_HEIGHT;
		return Math.max(0, content - (listBottom() - LIST_TOP));
	}

	/** Puts every row where the scroll leaves it, showing only those wholly inside the list. */
	private void layout() {
		scroll = Math.max(0, Math.min(scroll, maxScroll()));
		int left = (this.width - ROW_WIDTH) / 2;
		int y = LIST_TOP - scroll;
		for (Row row : rows) {
			row.place(left, y, inside(y));
			y += ROW_HEIGHT;
		}
		addButton.setX(left + ROW_WIDTH - REMOVE_WIDTH);
		addButton.setY(y);
		addButton.visible = inside(y);
	}

	private boolean inside(int y) {
		return y >= LIST_TOP && y + 20 <= listBottom();
	}

	private void addRow() {
		Row row = new Row("", FoliageBlacklist.Mode.DISABLED, false);
		row.add();
		rows.add(row);
		scroll = maxScroll();
		layout();
		setFocused(row.box);
	}

	private void removeRow(Row row) {
		removeWidget(row.box);
		removeWidget(row.mode);
		removeWidget(row.remove);
		rows.remove(row);
		layout();
	}

	//? <1.21.1 {
	/*@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
		return scrollBy(amount) || super.mouseScrolled(mouseX, mouseY, amount);
	}
	*///?} else {
	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		return scrollBy(scrollY) || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}
	//?}

	private boolean scrollBy(double amount) {
		if (maxScroll() == 0) {
			return false;
		}
		scroll -= (int) Math.round(amount * ROW_HEIGHT);
		layout();
		return true;
	}

	/** The player's lines as they stand, blank ones dropped unless they are kept for the window being built again. */
	private List<FoliageBlacklist.Entry> entries(boolean keepBlank) {
		List<FoliageBlacklist.Entry> entries = new ArrayList<>();
		for (Row row : rows) {
			String text = row.box.getValue().trim();
			if (!row.fixed() && (keepBlank || !text.isEmpty())) {
				entries.add(new FoliageBlacklist.Entry(text, row.mode.getValue()));
			}
		}
		return entries;
	}

	/** Saves the lines, a line naming nothing kept as written for when it does; the near foliage is meshed again. */
	@Override
	public void onClose() {
		List<FoliageBlacklist.Entry> entries = entries(false);
		if (!sameAs(entries, FoliageSettings.blacklist())) {
			FoliageSettings.setBlacklist(entries);
			FoliageSettings.save();
			Predicate<BlockState> changed = FoliageBlacklist.reload();
			GpuFoliageRenderer.blacklistChanged(changed);
		}
		//? >=26.2 {
		this.minecraft.setScreenAndShow(parent);
		//?} else {
		/*this.minecraft.setScreen(parent);
		*///?}
	}

	private static boolean sameAs(List<FoliageBlacklist.Entry> a, List<FoliageBlacklist.Entry> b) {
		if (a.size() != b.size()) {
			return false;
		}
		for (int i = 0; i < a.size(); i++) {
			if (!a.get(i).block.equals(b.get(i).block) || a.get(i).mode != b.get(i).mode) {
				return false;
			}
		}
		return true;
	}

	//? <=1.21.11 {
	/*@Override
	public void render(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		//? <1.21.1 {
		/^this.renderBackground(graphics);
		^///?}
		super.render(graphics, mouseX, mouseY, delta);
		graphics.drawCenteredString(this.font, this.title, this.width / 2, 15, 0xFFFFFFFF);
		graphics.drawCenteredString(this.font, Component.translatable("config.mc2_interactivefoliage.blacklist.help"),
				this.width / 2, 30, HINT_COLOR);
	}
	*///?} else {
	@Override
	public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
		super.extractRenderState(graphics, mouseX, mouseY, a);
		graphics.centeredText(this.font, this.title, this.width / 2, 15, 0xFFFFFFFF);
		graphics.centeredText(this.font, Component.translatable("config.mc2_interactivefoliage.blacklist.help"),
				this.width / 2, 30, HINT_COLOR);
	}
	//?}
}
