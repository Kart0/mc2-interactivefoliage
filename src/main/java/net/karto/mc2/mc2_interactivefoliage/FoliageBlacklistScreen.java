package net.karto.mc2.mc2_interactivefoliage;

import com.mojang.blaze3d.platform.InputConstants;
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

	/** How many suggestions show at once, and how tall each is. */
	private static final int SUGGESTIONS_SHOWN = 8;
	private static final int SUGGESTION_HEIGHT = 12;
	private static final int SUGGESTION_COLOR = 0xFFAAAAAA;
	private static final int SUGGESTION_SELECTED_COLOR = 0xFFFFFF55;
	private static final int SUGGESTION_BACKGROUND = 0xE0000000;

	private final BlacklistSuggestions suggester = new BlacklistSuggestions();
	/** The row being typed in, what its line held when the suggestions were worked out, and those suggestions. */
	private Row suggesting;
	private String suggestedFor;
	private List<BlacklistSuggestions.Suggestion> suggestions = List.of();
	/** The suggestion picked, and the first one the list shows. */
	private int selected;
	private int firstShown;
	/** A line the player closed the suggestions on: they stay closed until it changes. */
	private String dismissedFor;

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
			FoliageConfigScreen.show(box, shown);
			mode.setX(left + BOX_WIDTH + GAP);
			mode.setY(y);
			FoliageConfigScreen.show(mode, shown);
			if (remove != null) {
				remove.setX(left + BOX_WIDTH + GAP + MODE_WIDTH + GAP);
				remove.setY(y);
				FoliageConfigScreen.show(remove, shown);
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
		FoliageConfigScreen.show(addButton, inside(y));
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
		return suggestionsScrolled(mouseX, mouseY, amount) || scrollBy(amount)
				|| super.mouseScrolled(mouseX, mouseY, amount);
	}
	*///?} else {
	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		return suggestionsScrolled(mouseX, mouseY, scrollY) || scrollBy(scrollY)
				|| super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}
	//?}

	//? >=1.21.11 {
	@Override
	public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
		return suggestionKey(event.key()) || super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
		return suggestionClicked(event.x(), event.y()) || super.mouseClicked(event, doubleClick);
	}
	//?} else {
	/*@Override
	public boolean keyPressed(int key, int scanCode, int modifiers) {
		return suggestionKey(key) || super.keyPressed(key, scanCode, modifiers);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		return suggestionClicked(mouseX, mouseY) || super.mouseClicked(mouseX, mouseY, button);
	}
	*///?}

	// ------------------------------------------------------------------
	// Suggestions, as the chat offers a command's arguments
	// ------------------------------------------------------------------

	/** Works the suggestions out again whenever the line typed in, or the row typed in, changes. */
	private void updateSuggestions() {
		Row focused = null;
		for (Row row : rows) {
			if (!row.fixed() && FoliageConfigScreen.shown(row.box) && row.box.isFocused()) {
				focused = row;
			}
		}
		if (focused == null) {
			if (suggesting != null) {
				suggesting.box.setSuggestion(null);
			}
			suggesting = null;
			suggestedFor = null;
			suggestions = List.of();
			return;
		}
		String text = focused.box.getValue();
		if (focused == suggesting && text.equals(suggestedFor)) {
			return;
		}
		if (suggesting != null && suggesting != focused) {
			suggesting.box.setSuggestion(null);
		}
		suggesting = focused;
		suggestedFor = text;
		selected = 0;
		firstShown = 0;
		suggestions = text.equals(dismissedFor) ? List.of() : suggester.forLine(text);
		// Nothing left to offer for a line already written whole.
		if (suggestions.size() == 1 && suggestions.get(0).line().equals(text)) {
			suggestions = List.of();
		}
		showPicked();
	}

	/** Shows the rest of the picked suggestion in grey after what was typed, as the chat does. */
	private void showPicked() {
		if (suggesting == null) {
			return;
		}
		String text = suggesting.box.getValue();
		String line = suggestions.isEmpty() ? "" : suggestions.get(selected).line();
		suggesting.box.setSuggestion(line.startsWith(text) && line.length() > text.length()
				? line.substring(text.length()) : null);
	}

	private void accept() {
		suggesting.box.setValue(suggestions.get(selected).line());
		suggestedFor = null;
		updateSuggestions();
	}

	private void pick(int index) {
		selected = Math.floorMod(index, suggestions.size());
		if (selected < firstShown) {
			firstShown = selected;
		} else if (selected >= firstShown + SUGGESTIONS_SHOWN) {
			firstShown = selected - SUGGESTIONS_SHOWN + 1;
		}
		showPicked();
	}

	private boolean suggestionKey(int key) {
		if (suggestions.isEmpty()) {
			return false;
		}
		if (key == InputConstants.KEY_DOWN) {
			pick(selected + 1);
		} else if (key == InputConstants.KEY_UP) {
			pick(selected - 1);
		} else if (key == InputConstants.KEY_TAB || key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) {
			accept();
		} else if (key == InputConstants.KEY_ESCAPE) {
			// Closes the list, not the screen.
			dismissedFor = suggesting.box.getValue();
			suggestions = List.of();
			showPicked();
		} else {
			return false;
		}
		return true;
	}

	/** How many suggestions show: up to SUGGESTIONS_SHOWN. */
	private int suggestionsShown() {
		return Math.min(SUGGESTIONS_SHOWN, suggestions.size());
	}

	/** Under the row typed in, or above it where the window ends first. */
	private int suggestionsTop() {
		int below = suggesting.box.getY() + 21;
		int height = suggestionsShown() * SUGGESTION_HEIGHT;
		return below + height <= this.height ? below : suggesting.box.getY() - 1 - height;
	}

	private int suggestionsWidth() {
		int width = BOX_WIDTH;
		for (int i = firstShown; i < firstShown + suggestionsShown(); i++) {
			width = Math.max(width, this.font.width(suggestions.get(i).label()) + 6);
		}
		return width;
	}

	/** The suggestion under the pointer, or -1. */
	private int suggestionAt(double mouseX, double mouseY) {
		if (suggestions.isEmpty()) {
			return -1;
		}
		int left = suggesting.box.getX();
		int top = suggestionsTop();
		if (mouseX < left || mouseX >= left + suggestionsWidth() || mouseY < top
				|| mouseY >= top + suggestionsShown() * SUGGESTION_HEIGHT) {
			return -1;
		}
		return firstShown + (int) ((mouseY - top) / SUGGESTION_HEIGHT);
	}

	private boolean suggestionClicked(double mouseX, double mouseY) {
		int index = suggestionAt(mouseX, mouseY);
		if (index < 0) {
			return false;
		}
		selected = index;
		accept();
		return true;
	}

	private boolean suggestionsScrolled(double mouseX, double mouseY, double amount) {
		if (suggestionAt(mouseX, mouseY) < 0) {
			return false;
		}
		firstShown = Math.max(0, Math.min(firstShown - (int) Math.signum(amount),
				suggestions.size() - suggestionsShown()));
		pick(Math.max(firstShown, Math.min(selected, firstShown + suggestionsShown() - 1)));
		return true;
	}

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
		updateSuggestions();
		super.render(graphics, mouseX, mouseY, delta);
		graphics.drawCenteredString(this.font, this.title, this.width / 2, 15, 0xFFFFFFFF);
		graphics.drawCenteredString(this.font, Component.translatable("config.mc2_interactivefoliage.blacklist.help"),
				this.width / 2, 30, HINT_COLOR);
		if (!suggestions.isEmpty()) {
			//? >=1.21.11 {
			graphics.nextStratum();
			//?} else {
			/^graphics.pose().pushPose();
			graphics.pose().translate(0.0F, 0.0F, 400.0F);
			^///?}
			int left = suggesting.box.getX();
			int top = suggestionsTop();
			graphics.fill(left, top, left + suggestionsWidth(), top + suggestionsShown() * SUGGESTION_HEIGHT,
					SUGGESTION_BACKGROUND);
			for (int i = 0; i < suggestionsShown(); i++) {
				int index = firstShown + i;
				graphics.drawString(this.font, suggestions.get(index).label(), left + 3,
						top + 2 + i * SUGGESTION_HEIGHT, index == selected ? SUGGESTION_SELECTED_COLOR : SUGGESTION_COLOR);
			}
			//? <1.21.11 {
			/^graphics.pose().popPose();
			^///?}
		}
	}
	*///?} else {
	@Override
	//? >=26.4 {
	public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor graphics) {
	//?} else {
	/*public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
	*///?}
		updateSuggestions();
		//? >=26.4 {
		super.extractRenderState(graphics);
		//?} else {
		/*super.extractRenderState(graphics, mouseX, mouseY, a);
		*///?}
		graphics.centeredText(this.font, this.title, this.width / 2, 15, 0xFFFFFFFF);
		graphics.centeredText(this.font, Component.translatable("config.mc2_interactivefoliage.blacklist.help"),
				this.width / 2, 30, HINT_COLOR);
		if (!suggestions.isEmpty()) {
			// Over the rows, as the chat's list is over the world.
			graphics.nextStratum();
			int left = suggesting.box.getX();
			int top = suggestionsTop();
			graphics.fill(left, top, left + suggestionsWidth(), top + suggestionsShown() * SUGGESTION_HEIGHT,
					SUGGESTION_BACKGROUND);
			for (int i = 0; i < suggestionsShown(); i++) {
				int index = firstShown + i;
				graphics.text(this.font, suggestions.get(index).label(), left + 3,
						top + 2 + i * SUGGESTION_HEIGHT, index == selected ? SUGGESTION_SELECTED_COLOR : SUGGESTION_COLOR);
			}
		}
	}
	//?}
}
