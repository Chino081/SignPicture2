package net.teamfruit.signpic.mode;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.teamfruit.signpic.entry.EntryId;

import java.util.EnumSet;

public final class CurrentMode {
    public static final CurrentMode INSTANCE = new CurrentMode();

    private boolean shortening;
    private EntryId handSign = EntryId.BLANK;
    private EntryId entryId = EntryId.BLANK;
    private BlockPos previewPos;
    private Direction previewFacing = Direction.NORTH;
    private boolean previewWall;
    private int previewRotation;
    private Mode mode = Mode.NONE;
    private final EnumSet<State> states = EnumSet.noneOf(State.class);

    private CurrentMode() {
    }

    public boolean isShortening() {
        return shortening;
    }

    public void setShortening(boolean shortening) {
        this.shortening = shortening;
    }

    public void setMode(Mode mode) {
        this.mode = mode == null ? Mode.NONE : mode;
    }

    public void clearMode() {
        this.mode = Mode.NONE;
    }

    public boolean isMode() {
        return mode != Mode.NONE;
    }

    public boolean isMode(Mode mode) {
        return this.mode == mode;
    }

    public Mode mode() {
        return mode;
    }

    public void setState(State state, boolean enabled) {
        if (enabled) {
            states.add(state);
        } else {
            states.remove(state);
        }
    }

    public void toggleState(State state) {
        setState(state, !isState(state));
    }

    public boolean isState(State state) {
        return states.contains(state);
    }

    public boolean hasState() {
        return !states.isEmpty();
    }

    public EntryId entryId() {
        return entryId;
    }

    public void setEntryId(EntryId entryId) {
        this.entryId = entryId == null ? EntryId.BLANK : entryId;
    }

    public EntryId handSign() {
        return handSign;
    }

    public void setHandSign(EntryId handSign) {
        this.handSign = handSign == null ? EntryId.BLANK : handSign;
    }

    public void setPreview(BlockPos pos, Direction facing, boolean wall) {
        setPreview(pos, facing, wall, 0);
    }

    public void setPreview(BlockPos pos, Direction facing, boolean wall, int rotation) {
        this.previewPos = pos == null ? null : pos.immutable();
        this.previewFacing = facing == null ? Direction.NORTH : facing;
        this.previewWall = wall;
        this.previewRotation = rotation & 15;
    }

    public void clearPreview() {
        this.previewPos = null;
        this.previewWall = false;
        this.previewRotation = 0;
    }

    public boolean hasPreview() {
        return this.previewPos != null;
    }

    public BlockPos previewPos() {
        return this.previewPos;
    }

    public Direction previewFacing() {
        return this.previewFacing;
    }

    public boolean previewWall() {
        return this.previewWall;
    }

    public int previewRotation() {
        return this.previewRotation;
    }

    public enum Mode {
        PLACE("signpic.over.mode.place"),
        OPTION("signpic.over.mode.option"),
        SETPREVIEW("signpic.over.mode.setpreview"),
        NONE("signpic.over.mode.none");

        public final String messageKey;

        Mode(String messageKey) {
            this.messageKey = messageKey;
        }
    }

    public enum State {
        CONTINUE,
        SEE,
        PREVIEW,
        HIDE
    }
}
