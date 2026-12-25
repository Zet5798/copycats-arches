package com.copycatsarches.arch;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks each player's active arch span preset, optional single-segment index, and edge thickness layers.
 * Kept off ItemStack components so arch items remain 100% stackable in survival.
 */
public final class ArchPlacementState {

    public static final Selection DEFAULT = new Selection(ArchSpan.SPAN_1X1, -1, 0);

    private static final Map<UUID, Selection> SERVER_SELECTIONS = new ConcurrentHashMap<>();
    private static volatile Selection clientSelection = DEFAULT;

    private ArchPlacementState() {
    }

    public static Selection getSelection(@Nullable Player player) {
        if (player == null) {
            return DEFAULT;
        }
        if (player.level().isClientSide()) {
            return clientSelection;
        }
        return SERVER_SELECTIONS.getOrDefault(player.getUUID(), DEFAULT);
    }

    public static Selection getClientSelection() {
        return clientSelection;
    }

    public static void setClientSelection(Selection selection) {
        clientSelection = selection.normalized();
    }

    public static void setServerSelection(Player player, Selection selection) {
        SERVER_SELECTIONS.put(player.getUUID(), selection.normalized());
    }

    public static void clearServerPlayer(UUID uuid) {
        SERVER_SELECTIONS.remove(uuid);
    }

    public record Selection(ArchSpan span, int segmentIndex, int edgeLayers) {

        public Selection(ArchSpan span, int segmentIndex) {
            this(span, segmentIndex, 0);
        }

        public Selection normalized() {
            int clampedEdge = Mth.clamp(edgeLayers, 0, ArchCurveMath.MAX_EDGE_LAYERS);
            ArchPart[] parts = span.partsForEdge(clampedEdge * 2.0);
            int normalizedSeg = (segmentIndex < 0 || segmentIndex >= parts.length) ? -1 : segmentIndex;
            if (clampedEdge == edgeLayers && normalizedSeg == segmentIndex) {
                return this;
            }
            return new Selection(span, normalizedSeg, clampedEdge);
        }

        public double edgeVoxels() {
            return edgeLayers * 2.0;
        }

        public ArchPart primaryPart() {
            ArchPart[] parts = span.partsForEdge(edgeVoxels());
            if (segmentIndex >= 0 && segmentIndex < parts.length) {
                return parts[segmentIndex];
            }
            return parts.length > 0 ? parts[0] : span.anchorPart();
        }

        public boolean isFullSpanMode() {
            return segmentIndex < 0;
        }

        public Selection cycleSpan(int delta) {
            ArchSpan nextSpan = delta >= 0 ? span.next() : span.previous();
            return new Selection(nextSpan, -1, edgeLayers);
        }

        public Selection cycleSegment() {
            int count = span.partsForEdge(edgeVoxels()).length;
            if (count <= 1) {
                return new Selection(span, -1, edgeLayers);
            }
            if (segmentIndex < 0) {
                return new Selection(span, 0, edgeLayers);
            }
            int next = segmentIndex + 1;
            return new Selection(span, next >= count ? -1 : next, edgeLayers);
        }

        public Selection cycleEdge(int delta) {
            int total = ArchCurveMath.MAX_EDGE_LAYERS + 1;
            int nextEdge = Math.floorMod(edgeLayers + (delta >= 0 ? 1 : -1), total);
            return new Selection(span, -1, nextEdge).normalized();
        }
    }
}
