package com.elite2048.game

import org.junit.Assert.*
import org.junit.Test

class BackgammonRulesTest {
    private fun empty(turn:Int=1,dice:List<Int> = emptyList()) =
        BGState(List(24){0},turn=turn,dice=dice)

    @Test fun initialPositionHasFifteenCheckersPerSide() {
        val s=bgInitial()
        assertEquals(15,s.points.sumOf{it.coerceAtLeast(0)})
        assertEquals(15,s.points.sumOf{(-it).coerceAtLeast(0)})
    }

    @Test fun checkerOnBarMustEnterBeforeAnyOtherCheckerMoves() {
        val p=MutableList(24){0};p[0]= -1;p[10]=1
        val s=BGState(p,barW=1,turn=1,dice=listOf(1))
        val moves=bgAvailable(s)
        assertEquals(listOf(BGMove(-1,0,1,true)),moves)
        val next=bgFinish(s,moves.single())
        assertEquals(0,next.barW)
        assertEquals(1,next.barB)
        assertEquals(1,next.points[0])
    }

    @Test fun blockedBarEntryDoesNotAllowMovingAnotherChecker() {
        val p=MutableList(24){0};p[0]= -2;p[10]=1
        val s=BGState(p,barW=1,turn=1,dice=listOf(1))
        assertTrue(bgAvailable(s).isEmpty())
    }

    @Test fun hittingAnUnprotectedBlotSendsItToTheBar() {
        val p=MutableList(24){0};p[4]=1;p[6]= -1
        val s=BGState(p,turn=1,dice=listOf(2))
        val move=bgAvailable(s).single{it.from==4&&it.to==6}
        val next=bgFinish(s,move)
        assertEquals(1,next.barB)
        assertEquals(1,next.points[6])
        assertEquals(0,next.points[4])
    }

    @Test fun twoOpponentCheckersBlockThePoint() {
        val p=MutableList(24){0};p[4]=1;p[6]= -2
        val s=BGState(p,turn=1,dice=listOf(2))
        assertFalse(bgAvailable(s).any{it.from==4&&it.to==6})
    }

    @Test fun cannotBearOffBeforeAllCheckersAreHome() {
        val p=MutableList(24){0};p[20]=1;p[10]=1
        val s=BGState(p,turn=1,dice=listOf(4))
        assertFalse(bgMovesFor(s,1,4).any{it.to==24})
    }

    @Test fun exactBearingOffIsAllowedWhenAllCheckersAreHome() {
        val p=MutableList(24){0};p[20]=1
        val s=BGState(p,turn=1,dice=listOf(4))
        val move=bgAvailable(s).single()
        assertEquals(24,move.to)
        assertEquals(1,bgFinish(s,move).offW)
    }

    @Test fun oversizedDieCannotSkipACloserCheckerOnAHigherPoint() {
        val p=MutableList(24){0};p[20]=1;p[22]=1
        val s=BGState(p,turn=1,dice=listOf(5))
        assertFalse(bgMovesFor(s,1,5).any{it.from==20&&it.to==24})
    }

    @Test fun oversizedDieCanBearOffOnlyWhenNoCheckerIsOnAHigherPoint() {
        val p=MutableList(24){0};p[20]=1
        val s=BGState(p,turn=1,dice=listOf(5))
        assertTrue(bgMovesFor(s,1,5).any{it.from==20&&it.to==24})
    }

    @Test fun engineRequiresUsingBothDiceWhenBothCanBePlayed() {
        val p=MutableList(24){0};p[0]=1
        val s=BGState(p,turn=1,dice=listOf(1,2))
        val first=bgAvailable(s)
        assertTrue(first.any{it.die==1})
        assertTrue(first.any{it.die==2})
        val after=bgFinish(s,first.first())
        assertEquals(1,after.dice.size)
        assertTrue(bgAvailable(after).isNotEmpty())
    }

    @Test fun whenOnlyOneOfTwoDiceCanBePlayedTheHigherDieIsRequired() {
        val p=MutableList(24){0};p[0]=1;p[1]= -2
        val s=BGState(p,turn=1,dice=listOf(1,6))
        val moves=bgAvailable(s)
        assertTrue(moves.isNotEmpty())
        assertTrue(moves.all{it.die==6})
    }

    @Test fun doublesCanBeUsedAsFourSeparateMoves() {
        val p=MutableList(24){0};p[0]=5
        var s=BGState(p,turn=1,dice=listOf(1,1,1,1))
        repeat(4) {
            val move=bgAvailable(s).first()
            s=bgFinish(s,move)
        }
        assertTrue(s.dice.isEmpty())
        assertEquals(5,s.points.sum())
    }

    @Test fun darkSideCanBearOffWithMirroredRules() {
        val p=MutableList(24){0};p[3]= -1
        val s=BGState(p,turn=2,dice=listOf(4))
        val move=bgAvailable(s).single()
        assertEquals(-2,move.to)
        assertEquals(1,bgFinish(s,move).offB)
    }
}
