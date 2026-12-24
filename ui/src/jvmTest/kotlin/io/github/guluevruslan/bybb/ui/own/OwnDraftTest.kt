package io.github.guluevruslan.bybb.ui.own

import io.github.guluevruslan.bybb.core.color.ProgramColor
import io.github.guluevruslan.bybb.core.model.CatalogSection
import io.github.guluevruslan.bybb.core.model.MuscleGroup
import io.github.guluevruslan.bybb.core.model.SetKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OwnDraftTest {
    @Test
    fun defaultsDescribeAnEmptyExercise() {
        val draft = OwnDraft()

        assertFalse(draft.activity)
        assertEquals("", draft.name)
        assertNull(draft.move)
        assertNull(draft.group)
        assertEquals(SetKind.WEIGHT_REPS, draft.kind)
        assertEquals(ProgramColor.MAIN.first(), draft.color)
        assertFalse(draft.canCreate)
    }

    @Test
    fun exerciseNeedsANameAndAGroup() {
        assertFalse(OwnDraft(name = "Тяга гантели").canCreate)
        assertFalse(OwnDraft(name = "   ", group = MuscleGroup.BACK).canCreate)
        assertFalse(OwnDraft(name = " \t ", group = MuscleGroup.BACK).canCreate)
        assertTrue(OwnDraft(name = "Тяга гантели", group = MuscleGroup.BACK).canCreate)
        assertTrue(OwnDraft(name = "Планка", group = MuscleGroup.ABS, kind = SetKind.TIME).canCreate)
    }

    @Test
    fun activityNeedsOnlyAName() {
        assertFalse(OwnDraft(activity = true).canCreate)
        assertFalse(OwnDraft(activity = true, name = "   ").canCreate)
        assertTrue(OwnDraft(activity = true, name = "Дыхание").canCreate)
        assertTrue(OwnDraft(activity = true, name = "Дыхание", group = MuscleGroup.BACK).canCreate)
    }

    @Test
    fun toNewExerciseTrimsAndKeepsExerciseFields() {
        val color = ProgramColor(0x0B7A53)
        val new = OwnDraft(
            name = "  Тяга гантели  ",
            move = "row",
            group = MuscleGroup.BACK,
            kind = SetKind.REPS,
            color = color,
        ).toNewExercise()

        assertEquals("Тяга гантели", new.name)
        assertEquals(CatalogSection.EXERCISE, new.section)
        assertEquals(MuscleGroup.BACK, new.group)
        assertEquals(SetKind.REPS, new.kind)
        assertEquals("row", new.move)
        assertEquals(color, new.color)
    }

    @Test
    fun toNewExerciseAllowsNoMove() {
        val new = OwnDraft(
            name = "Жим гантелей",
            move = null,
            group = MuscleGroup.CHEST,
            kind = SetKind.WEIGHT_REPS,
        ).toNewExercise()

        assertNull(new.move)
        assertEquals(SetKind.WEIGHT_REPS, new.kind)
        assertEquals(MuscleGroup.CHEST, new.group)
    }

    @Test
    fun toNewExerciseMakesAnActivityTimeOnly() {
        val new = OwnDraft(
            activity = true,
            name = "  Растяжка  ",
            move = "stretch",
            group = MuscleGroup.LEGS,
            kind = SetKind.DISTANCE_TIME,
            color = ProgramColor.MAIN[3],
        ).toNewExercise()

        assertEquals("Растяжка", new.name)
        assertEquals(CatalogSection.ACTIVITY, new.section)
        assertNull(new.group)
        assertEquals(SetKind.TIME, new.kind)
        assertEquals("stretch", new.move)
        assertEquals(ProgramColor.MAIN[3], new.color)
    }
}
