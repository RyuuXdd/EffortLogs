package com.nguyenbaolong.myapplication.feature.quickmove.domain

import java.util.Locale
import kotlin.random.Random

enum class QuickMoveCategory(val label: String) {
    ALL("All"),
    AT_DESK("At Desk"),
    ENERGIZE("Energize"),
    STRENGTH("Strength"),
    STRETCH("Stretch")
}

enum class QuickMoveDifficulty(val label: String) {
    EASY("Easy"),
    MODERATE("Moderate"),
    BRISK("Brisk")
}

data class QuickMoveExercise(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: QuickMoveCategory,
    val durationSeconds: Int,
    val targetRepsLabel: String,
    val difficulty: QuickMoveDifficulty,
    val instructions: List<String>,
    val xpReward: Int = 15
)

/**
 * 100% offline library and smart anti-repeat randomizer for Quick Move micro-exercises.
 */
object QuickMoveEngine {

    val allExercises: List<QuickMoveExercise> = listOf(
        // ── AT DESK (6) ───────────────────────────────────────────────────────
        QuickMoveExercise(
            id = "desk_shoulder_neck",
            title = "Desk Shoulder & Neck Reset",
            subtitle = "Melt away screen tension in under a minute",
            category = QuickMoveCategory.AT_DESK,
            durationSeconds = 45,
            targetRepsLabel = "45 sec",
            difficulty = QuickMoveDifficulty.EASY,
            instructions = listOf(
                "Sit tall with feet flat and relax your jaw.",
                "Roll both shoulders slowly backward 8 times, then forward 8 times.",
                "Gently tilt right ear toward right shoulder for 10s, then switch sides."
            )
        ),
        QuickMoveExercise(
            id = "desk_wrist_mobility",
            title = "Wrist & Forearm Mobility",
            subtitle = "Refresh typing hands and stiff forearms",
            category = QuickMoveCategory.AT_DESK,
            durationSeconds = 45,
            targetRepsLabel = "45 sec",
            difficulty = QuickMoveDifficulty.EASY,
            instructions = listOf(
                "Extend one arm forward with palm facing out and fingers up.",
                "Gently pull fingers back with the opposite hand for 12 seconds.",
                "Shake out both hands and draw 10 slow wrist circles each way."
            )
        ),
        QuickMoveExercise(
            id = "desk_spinal_twist",
            title = "Seated Spinal Twist",
            subtitle = "Unlock stiffness across your mid-back",
            category = QuickMoveCategory.AT_DESK,
            durationSeconds = 60,
            targetRepsLabel = "30s each side",
            difficulty = QuickMoveDifficulty.EASY,
            instructions = listOf(
                "Sit near the front edge of your chair with spine lifted tall.",
                "Place right hand on the backrest and left hand on right knee.",
                "Inhale tall, exhale gently into the twist for 30s, then switch."
            )
        ),
        QuickMoveExercise(
            id = "desk_leg_extensions",
            title = "Seated Leg Extensions",
            subtitle = "Boost circulation in your legs without leaving your desk",
            category = QuickMoveCategory.AT_DESK,
            durationSeconds = 60,
            targetRepsLabel = "16 reps",
            difficulty = QuickMoveDifficulty.EASY,
            instructions = listOf(
                "Sit upright holding the sides of your chair for stability.",
                "Straighten your right leg fully, squeeze the quad for 2 seconds, and lower.",
                "Alternate legs smoothly for 8 reps per side."
            )
        ),
        QuickMoveExercise(
            id = "desk_eye_posture",
            title = "Eye 20-20-20 & Posture Reset",
            subtitle = "Rest tired eyes and realign your spine",
            category = QuickMoveCategory.AT_DESK,
            durationSeconds = 45,
            targetRepsLabel = "45 sec",
            difficulty = QuickMoveDifficulty.EASY,
            instructions = listOf(
                "Look at an object at least 20 feet (6 meters) away for 20 seconds.",
                "Tuck your chin slightly back so ears align directly over shoulders.",
                "Take three slow deep belly breaths before returning to your screen."
            )
        ),
        QuickMoveExercise(
            id = "desk_chest_opener",
            title = "Box Breathing & Chest Opener",
            subtitle = "Open rounded shoulders and calm mental noise",
            category = QuickMoveCategory.AT_DESK,
            durationSeconds = 60,
            targetRepsLabel = "4 slow cycles",
            difficulty = QuickMoveDifficulty.EASY,
            instructions = listOf(
                "Clasp your hands behind your back or pull elbows wide in a goalpost shape.",
                "Inhale for 4 seconds while lifting your chest gently.",
                "Hold 4 seconds, exhale 4 seconds, and pause 4 seconds."
            )
        ),

        // ── ENERGIZE (6) ──────────────────────────────────────────────────────
        QuickMoveExercise(
            id = "energize_jumping_jacks",
            title = "Jumping Jacks Burst",
            subtitle = "Instant heart-rate lift to beat afternoon fog",
            category = QuickMoveCategory.ENERGIZE,
            durationSeconds = 45,
            targetRepsLabel = "45 sec",
            difficulty = QuickMoveDifficulty.BRISK,
            instructions = listOf(
                "Stand tall with feet together and arms resting at your sides.",
                "Jump feet wide while sweeping both arms smoothly overhead.",
                "Land softly on the balls of your feet and keep a steady rhythm."
            )
        ),
        QuickMoveExercise(
            id = "energize_high_knees",
            title = "High Knees Sprint",
            subtitle = "Fast 30-second cardio spark",
            category = QuickMoveCategory.ENERGIZE,
            durationSeconds = 30,
            targetRepsLabel = "30 sec",
            difficulty = QuickMoveDifficulty.BRISK,
            instructions = listOf(
                "Stand tall with core braced and elbows bent at 90 degrees.",
                "Drive one knee up toward hip height, then quickly switch legs.",
                "Pump your arms in sync and land lightly on your forefeet."
            )
        ),
        QuickMoveExercise(
            id = "energize_butt_kicks",
            title = "Quick Butt Kicks",
            subtitle = "Wake up hamstrings and get blood flowing",
            category = QuickMoveCategory.ENERGIZE,
            durationSeconds = 45,
            targetRepsLabel = "45 sec",
            difficulty = QuickMoveDifficulty.MODERATE,
            instructions = listOf(
                "Jog lightly in place while keeping your torso upright.",
                "Snap each heel smoothly up toward your glutes.",
                "Keep shoulders relaxed and maintain quick, light footfalls."
            )
        ),
        QuickMoveExercise(
            id = "energize_shadow_boxing",
            title = "Shadow Boxing Flurry",
            subtitle = "Shake off stress with playful rhythmic punches",
            category = QuickMoveCategory.ENERGIZE,
            durationSeconds = 60,
            targetRepsLabel = "60 sec",
            difficulty = QuickMoveDifficulty.MODERATE,
            instructions = listOf(
                "Stand in a light athletic stance with hands up by your chin.",
                "Throw crisp jab-cross combos forward while pivoting your hips lightly.",
                "Keep elbows soft—never lock out fully—and breathe out on each punch."
            )
        ),
        QuickMoveExercise(
            id = "energize_fast_feet",
            title = "Fast Feet Shuffle",
            subtitle = "Athletic agility drill right where you stand",
            category = QuickMoveCategory.ENERGIZE,
            durationSeconds = 45,
            targetRepsLabel = "45 sec",
            difficulty = QuickMoveDifficulty.BRISK,
            instructions = listOf(
                "Drop into a shallow quarter-squat with weight on your toes.",
                "Tap feet rapidly in place as quickly and quietly as possible.",
                "Keep your chest up and take short controlled breaths."
            )
        ),
        QuickMoveExercise(
            id = "energize_march_reach",
            title = "March & Overhead Reach",
            subtitle = "Low-impact full-body energy boost",
            category = QuickMoveCategory.ENERGIZE,
            durationSeconds = 60,
            targetRepsLabel = "20 reps",
            difficulty = QuickMoveDifficulty.EASY,
            instructions = listOf(
                "March steadily in place lifting each knee comfortably high.",
                "Reach the opposite arm straight up overhead with every step.",
                "Stay tall through your core and find a brisk, upbeat tempo."
            )
        ),

        // ── STRENGTH (6) ──────────────────────────────────────────────────────
        QuickMoveExercise(
            id = "strength_squats",
            title = "Bodyweight Squats",
            subtitle = "Build lower-body strength and wake up major muscles",
            category = QuickMoveCategory.STRENGTH,
            durationSeconds = 60,
            targetRepsLabel = "20 reps",
            difficulty = QuickMoveDifficulty.MODERATE,
            instructions = listOf(
                "Stand with feet shoulder-width apart and toes turned slightly out.",
                "Sit hips back and down while keeping your chest lifted and heels grounded.",
                "Drive firmly through your feet to stand tall and squeeze glutes at the top."
            )
        ),
        QuickMoveExercise(
            id = "strength_pushups",
            title = "Classic Push-Up Mini Set",
            subtitle = "Quick upper-body and core activation",
            category = QuickMoveCategory.STRENGTH,
            durationSeconds = 60,
            targetRepsLabel = "12 reps",
            difficulty = QuickMoveDifficulty.BRISK,
            instructions = listOf(
                "Place hands slightly wider than shoulders (floor, knees, or sturdy desk).",
                "Keep body in a straight line from head to heels as you lower chest down.",
                "Press smoothly back up while exhaling and keeping elbows at ~45 degrees."
            )
        ),
        QuickMoveExercise(
            id = "strength_wall_sit",
            title = "Wall Sit Challenge",
            subtitle = "Isometric quad burn you can do anywhere",
            category = QuickMoveCategory.STRENGTH,
            durationSeconds = 45,
            targetRepsLabel = "45 sec hold",
            difficulty = QuickMoveDifficulty.MODERATE,
            instructions = listOf(
                "Press your back flat against a clear wall and step feet forward.",
                "Slide down until thighs are near parallel to the floor and knees stack over ankles.",
                "Keep hands off your thighs and breathe calmly until the timer rings."
            )
        ),
        QuickMoveExercise(
            id = "strength_plank_hold",
            title = "Core Plank Hold",
            subtitle = "Solidify posture and core stability in 45 seconds",
            category = QuickMoveCategory.STRENGTH,
            durationSeconds = 45,
            targetRepsLabel = "45 sec hold",
            difficulty = QuickMoveDifficulty.MODERATE,
            instructions = listOf(
                "Rest forearms on the floor with elbows directly beneath your shoulders.",
                "Brace your abs and glutes so your body forms a straight line.",
                "Look slightly ahead of your hands and avoid letting hips sag."
            )
        ),
        QuickMoveExercise(
            id = "strength_reverse_lunges",
            title = "Alternating Reverse Lunges",
            subtitle = "Balance, glutes, and leg strength in one smooth move",
            category = QuickMoveCategory.STRENGTH,
            durationSeconds = 75,
            targetRepsLabel = "16 reps",
            difficulty = QuickMoveDifficulty.MODERATE,
            instructions = listOf(
                "Stand tall with hands on hips or clasped lightly in front of chest.",
                "Step one foot back and lower both knees toward 90-degree angles.",
                "Push through your front heel to return to standing and switch sides."
            )
        ),
        QuickMoveExercise(
            id = "strength_calf_raises",
            title = "Standing Calf Raises",
            subtitle = "Strengthen ankles and refresh tired legs",
            category = QuickMoveCategory.STRENGTH,
            durationSeconds = 60,
            targetRepsLabel = "25 reps",
            difficulty = QuickMoveDifficulty.EASY,
            instructions = listOf(
                "Stand tall with feet hip-width apart (hold a desk lightly for balance if needed).",
                "Rise high onto the balls of your feet and pause for 1 full second.",
                "Lower your heels slowly with control and repeat."
            )
        ),

        // ── STRETCH (6) ───────────────────────────────────────────────────────
        QuickMoveExercise(
            id = "stretch_hip_quad",
            title = "Standing Hip & Quad Stretch",
            subtitle = "Undo hours of sitting in sixty seconds",
            category = QuickMoveCategory.STRETCH,
            durationSeconds = 60,
            targetRepsLabel = "30s each side",
            difficulty = QuickMoveDifficulty.EASY,
            instructions = listOf(
                "Stand tall with one hand resting on a wall or desk for balance.",
                "Bend your other knee and gently hold your ankle behind you.",
                "Keep knees close together, tuck pelvis lightly, hold 30s, then switch."
            )
        ),
        QuickMoveExercise(
            id = "stretch_thoracic_twist",
            title = "Standing Thoracic Twist",
            subtitle = "Restore fluid upper-back rotation",
            category = QuickMoveCategory.STRETCH,
            durationSeconds = 60,
            targetRepsLabel = "12 twists",
            difficulty = QuickMoveDifficulty.EASY,
            instructions = listOf(
                "Stand with feet slightly wider than hip-width and knees soft.",
                "Swing arms smoothly from side to side, letting hands tap your ribs gently.",
                "Pivot your back heel naturally and follow the motion with your gaze."
            )
        ),
        QuickMoveExercise(
            id = "stretch_hamstring_fold",
            title = "Forward Fold Hamstring Release",
            subtitle = "Decompress lower back and tight hamstrings",
            category = QuickMoveCategory.STRETCH,
            durationSeconds = 60,
            targetRepsLabel = "60 sec",
            difficulty = QuickMoveDifficulty.EASY,
            instructions = listOf(
                "Stand hip-width apart with a generous soft bend in your knees.",
                "Hinge smoothly from the hips and let your head and arms hang heavy.",
                "Sway gently side to side and roll slowly back up one vertebra at a time."
            )
        ),
        QuickMoveExercise(
            id = "stretch_doorway_chest",
            title = "Doorway Chest & Shoulder Open",
            subtitle = "Counteract forward-hunched posture instantly",
            category = QuickMoveCategory.STRETCH,
            durationSeconds = 60,
            targetRepsLabel = "60 sec",
            difficulty = QuickMoveDifficulty.EASY,
            instructions = listOf(
                "Stand in an open doorway with forearms resting on each side frame.",
                "Take one small step forward until you feel a gentle stretch across your chest.",
                "Keep ribs tucked down and breathe deeply for the full hold."
            )
        ),
        QuickMoveExercise(
            id = "stretch_standing_cat_cow",
            title = "Cat-Cow Standing Flow",
            subtitle = "Lubricate your spine with rhythmic movement",
            category = QuickMoveCategory.STRETCH,
            durationSeconds = 75,
            targetRepsLabel = "10 flows",
            difficulty = QuickMoveDifficulty.EASY,
            instructions = listOf(
                "Stand with knees slightly bent and hands resting above your knees.",
                "Inhale as you arch your back gently and lift your gaze forward.",
                "Exhale as you round your spine up toward the ceiling and tuck your chin."
            )
        ),
        QuickMoveExercise(
            id = "stretch_side_bend",
            title = "Full-Body Reach & Side Bend",
            subtitle = "Lengthen ribs, lats, and obliques deeply",
            category = QuickMoveCategory.STRETCH,
            durationSeconds = 90,
            targetRepsLabel = "45s each side",
            difficulty = QuickMoveDifficulty.EASY,
            instructions = listOf(
                "Stand tall and reach both arms straight overhead, interlacing fingers.",
                "Lean gently to the right while grounding your left heel firmly into the floor.",
                "Breathe deeply into your left ribcage for 45s, then switch to the left."
            )
        )
    )

    /** Returns all exercises matching [category], or all 24 exercises for [QuickMoveCategory.ALL]. */
    fun exercisesFor(category: QuickMoveCategory): List<QuickMoveExercise> =
        if (category == QuickMoveCategory.ALL) allExercises
        else allExercises.filter { it.category == category }

    /**
     * Picks a random exercise within [category], avoiding the last 3 IDs in [excludeIds]
     * whenever candidates remain available. Safely falls back to the full category pool otherwise.
     */
    fun pickRandomExercise(
        category: QuickMoveCategory = QuickMoveCategory.ALL,
        excludeIds: Collection<String> = emptyList(),
        random: Random = Random.Default
    ): QuickMoveExercise {
        val pool = exercisesFor(category)
        val recentExcluded = excludeIds.toList().takeLast(3).toSet()
        val freshCandidates = pool.filterNot { it.id in recentExcluded }
        val activePool = freshCandidates.ifEmpty { pool }
        return activePool[random.nextInt(activePool.size)]
    }

    /** Formats a non-negative duration in seconds into `MM:SS` (e.g. `75 -> "01:15"`). */
    fun formatTimerMmSs(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}
