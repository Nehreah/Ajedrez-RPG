package com.ajedrezrpg.shared.domain.chess

import com.ajedrezrpg.shared.domain.army.*

/** Only the public appearance travels. Slot IDs cannot collide across kingdoms. */
object DuelRules {
    private val slots = ArmyFactory.createInitialRoster().sortedBy { it.startingSquare }
    private fun clean(s: String) = s.filter { it >= ' ' && it != '|' && it != '\u007f' }
        .trim().take(48).ifBlank { "Soldado" }

    fun roster(profile: KingdomProfile): String = buildList {
        add(profile.order.name)
        add(clean(profile.name))
        for (slot in slots) {
            val unit = profile.soldiers.single { it.startingSquare == slot.startingSquare }
            require(unit.baseClass == slot.baseClass)
            add(clean(unit.name))
            add(unit.appearanceFor(unit.baseClass).armorStyle.name)
            add(unit.emblem.name)
        }
    }.joinToString("|")

    fun decode(text: String, side: Side): KingdomProfile {
        val f = text.split('|', limit = 51)
        require(f.size == 50 && f[1] == clean(f[1]))
        val units = slots.mapIndexed { index, slot ->
            val i = index * 3 + 2
            require(f[i] == clean(f[i]))
            slot.copy(id = side.name + slot.startingSquare, name = f[i],
                emblem = SoldierEmblem.valueOf(f[i + 2]),
                appearancesByClass = mapOf(slot.baseClass to SoldierAppearance(ArmorStyle.valueOf(f[i+1]))))
        }
        return ArmyFactory.createKingdom(f[1], SoldierOrder.valueOf(f[0])).copy(soldiers = units)
    }

    fun start(white: KingdomProfile, black: KingdomProfile): MatchState =
        MatchFactory.createMatch(MatchScenario.CLASSIC_LOCAL, white, "duel").copy(
            initialBlackIdsBySquare = black.soldiers.associate {
                val sq = it.startingSquare
                (sq.take(1) + (9 - sq.last().digitToInt())) to it.id
            })

    fun play(state: MatchState, side: Side, revision: Long, action: String): MatchState {
        require(revision == state.revision)
        val current = MatchEngine.position(state)
        require(current.sideToMove == side && MatchEngine.outcome(state, current) is GameOutcome.Ongoing)
        if (action.startsWith("draw:")) {
            return requireNotNull(MatchEngine.claimDraw(state, DrawClaim.valueOf(action.substring(5))))
        }
        val legal = ChessRules.legalMoves(current).single { it.uci == action }
        return MatchEngine.applyLegalMove(state, current, legal)
    }

    // A broken link can leave exactly one sent move unacknowledged.
    fun resume(state: MatchState, mine: List<String>, theirs: List<String>, remote: Side): MatchState {
        require(kotlin.math.abs(mine.size - theirs.size) <= 1)
        require(mine.take(theirs.size) == theirs.take(mine.size))
        if (mine.size > theirs.size) {
            require((if (theirs.size % 2 == 0) Side.WHITE else Side.BLACK) != remote)
        }
        return if (theirs.size > mine.size) play(state, remote, state.revision, theirs.last()) else state
    }
}
