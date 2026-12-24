package io.github.guluevruslan.bybb.core.catalog

data class ExerciseGuide(
    val musclesEn: String,
    val musclesRu: String,
    val stepsEn: List<String>,
    val stepsRu: List<String>,
) {
    fun muscles(language: String): String = if (language == "ru") musclesRu else musclesEn

    fun steps(language: String): List<String> = if (language == "ru") stepsRu else stepsEn
}

object ExerciseGuides {
    private val guides: Map<String, ExerciseGuide> = mapOf(
        "row" to ExerciseGuide(
            musclesEn = "Lats, mid back",
            musclesRu = "Широчайшие, середина спины",
            stepsEn = listOf(
                "Bend forward, back straight, knees slightly bent.",
                "Pull the bar to your stomach, elbows go back.",
                "Lower slowly, do not round your back.",
            ),
            stepsRu = listOf(
                "Наклонитесь, спина прямая, колени чуть согнуты.",
                "Тяните штангу к животу, локти идут назад.",
                "Опускайте медленно, спину не округляйте.",
            ),
        ),
        "squat" to ExerciseGuide(
            musclesEn = "Front thighs, glutes",
            musclesRu = "Передняя часть бедра, ягодицы",
            stepsEn = listOf(
                "Put the bar on your upper back, feet shoulder-width apart.",
                "Go down, hips back, knees in line with your feet.",
                "Stand up, pushing with the whole foot.",
            ),
            stepsRu = listOf(
                "Положите штангу на верх спины, стопы на ширине плеч.",
                "Опускайтесь, отводя таз назад, колени по линии стоп.",
                "Поднимайтесь, упираясь всей стопой.",
            ),
        ),
        "bench" to ExerciseGuide(
            musclesEn = "Chest, triceps",
            musclesRu = "Грудь, трицепс",
            stepsEn = listOf(
                "Lie down, shoulder blades together, feet on the floor.",
                "Lower the bar to the middle of your chest.",
                "Press up, keeping your hips on the bench.",
            ),
            stepsRu = listOf(
                "Лягте, сведите лопатки, стопы на полу.",
                "Опустите штангу к середине груди.",
                "Выжмите вверх, не отрывая таз от скамьи.",
            ),
        ),
        "pullup" to ExerciseGuide(
            musclesEn = "Lats, biceps",
            musclesRu = "Широчайшие, бицепс",
            stepsEn = listOf(
                "Hold the bar slightly wider than your shoulders.",
                "Pull your chest to the bar, elbows go down.",
                "Lower slowly until your arms are straight.",
            ),
            stepsRu = listOf(
                "Возьмитесь за перекладину чуть шире плеч.",
                "Тяните грудь к перекладине, локти идут вниз.",
                "Опускайтесь медленно, до прямых рук.",
            ),
        ),
        "deadlift" to ExerciseGuide(
            musclesEn = "Back, glutes, back thighs",
            musclesRu = "Спина, ягодицы, задняя часть бедра",
            stepsEn = listOf(
                "Stand with the bar over the middle of your feet.",
                "Lift with a straight back, the bar goes along your legs.",
                "Stand tall and lower the bar the same way.",
            ),
            stepsRu = listOf(
                "Встаньте так, чтобы гриф был над серединой стопы.",
                "Поднимайте с прямой спиной, гриф идёт вдоль ног.",
                "Выпрямитесь и опустите штангу тем же путём.",
            ),
        ),
        "press" to ExerciseGuide(
            musclesEn = "Shoulders, triceps",
            musclesRu = "Плечи, трицепс",
            stepsEn = listOf(
                "Hold the bar at your upper chest, brace your stomach.",
                "Press up without arching your lower back.",
                "Lower it back under control.",
            ),
            stepsRu = listOf(
                "Держите штангу у верха груди, напрягите живот.",
                "Выжмите вверх, не прогибая поясницу.",
                "Опустите обратно под контролем.",
            ),
        ),
        "curl" to ExerciseGuide(
            musclesEn = "Biceps",
            musclesRu = "Бицепс",
            stepsEn = listOf(
                "Stand straight, elbows close to your body.",
                "Bend your arms without swinging.",
                "Lower slowly, all the way down.",
            ),
            stepsRu = listOf(
                "Встаньте прямо, локти прижаты к телу.",
                "Согните руки, не раскачиваясь.",
                "Опускайте медленно, до конца.",
            ),
        ),
        "pulldown" to ExerciseGuide(
            musclesEn = "Lats, biceps",
            musclesRu = "Широчайшие, бицепс",
            stepsEn = listOf(
                "Sit down, hold the bar slightly wider than your shoulders.",
                "Pull to your upper chest, shoulder blades down.",
                "Return slowly, do not drop the weight.",
            ),
            stepsRu = listOf(
                "Сядьте, возьмитесь за рукоять чуть шире плеч.",
                "Тяните к верху груди, лопатки вниз.",
                "Возвращайте медленно, не бросая вес.",
            ),
        ),
        "cablerow" to ExerciseGuide(
            musclesEn = "Mid back, lats",
            musclesRu = "Середина спины, широчайшие",
            stepsEn = listOf(
                "Sit straight, knees slightly bent.",
                "Pull the handle to your stomach, shoulder blades together.",
                "Return slowly, do not round your back.",
            ),
            stepsRu = listOf(
                "Сядьте прямо, колени чуть согнуты.",
                "Тяните рукоять к животу, сводя лопатки.",
                "Возвращайте медленно, не округляя спину.",
            ),
        ),
        "plank" to ExerciseGuide(
            musclesEn = "Abs",
            musclesRu = "Пресс",
            stepsEn = listOf(
                "Stand on your forearms and toes.",
                "Keep your body in a straight line.",
                "Do not lift your hips and breathe evenly.",
            ),
            stepsRu = listOf(
                "Встаньте на предплечья и носки.",
                "Держите тело прямой линией.",
                "Не поднимайте таз и дышите ровно.",
            ),
        ),
    )

    fun byId(id: String): ExerciseGuide? = guides[id]
}
