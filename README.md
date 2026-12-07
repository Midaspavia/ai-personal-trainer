# AI Personal Trainer

A desktop app that watches you train through the webcam, counts repetitions and gives live feedback on your form. Java 21 and JavaFX, with a Python pose detection server (MediaPipe, OpenCV).

## About this repository

Team project at ZHAW (module PM3, Software Engineering). This is a cleaned-up copy for my portfolio; the commit history of the original repository is not included.

### My contribution (Midas Pavia Dominguez)

- JUnit tests for the exercise strategies, repetition counters, strategy factory, trainer and image processing
- Javadoc for parts of the model

---

## Requirements

***

**Java**: Version 21 or newer must be installed.

**Python**: Version 3.10 needs to be installed with pip.

**Camera**: A working webcam is required for pose detection during exercise execution.

## Installation Instructions

***

Follow the steps below to run the programme locally on your computer:

### 1. Clone the Repository

```bash
git clone https://github.com/Midaspavia/ai-personal-trainer.git
```

### 2. Setup Python Virtual Environment

If there is no venv in the project, add to the project structure a venv with Python 3.10.

In IntelliJ IDEA:
- Go to **File → Project Structure**
- Add to the SDK a Python venv with Python 3.10 version

### 3. Create Virtual Environment

Navigate to the project folder:
```bash
cd ai-personal-trainer
```

Execute the setup command:
```bash
./gradlew createVenv
```

This will:
- Create a Python virtual environment
- Install required dependencies (MediaPipe, OpenCV, etc.)
- Setup the pose detection server

### 4. Run the Application

Start the application with:
```bash
./gradlew run
```

This will:
- Launch the Python pose detection server automatically
- Start the JavaFX user interface
- Initialize the camera for pose detection



### Main Features

**Start the Application**: The user starts the application using the provided Gradle command. The Python pose detection server launches automatically, and the camera initializes.

**Select a Workout**: The user can choose from predefined workouts:
- **Leg Day**: Focuses on lower body exercises (squats)
- **Upper Body**: Focuses on upper body exercises (push-ups)
- **Cardio**: Focuses on cardiovascular exercises (jumping jacks)
- **Full Body**: Combination of all exercise types

**Create Custom Workout**: Users can create their own workout by selecting exercises:
- Browse available exercises from `exercises.json`
- Add exercises to custom workout
- Set target repetitions (default: 10 reps)
- Save and start custom workout

**Perform Exercises**: Each exercise is performed in sequence:
- Camera feed displays with skeleton overlay
- Real-time pose detection using MediaPipe
- Current repetition count displayed
- Visual feedback for form quality

**Real-Time Form Evaluation**: The application checks exercise form and provides live feedback:
- **Squats**: Knee angle depth, leg symmetry, hip/knee/ankle alignment
- **Push-ups**: Elbow depth, arm symmetry, back straightness
- **Jumping Jacks**: Arm/leg coordination, full range of motion

**Receive Feedback**: After completing an exercise, a summary is displayed:
- Total repetitions completed
- Score for each repetition (0-100%)
- Average form quality
- Specific improvement tips

**End the Application**: The application closes when all exercises are completed or user exits.

### Exercise Evaluation

The application uses three main strategies for exercise evaluation:

1. **SquatStrategy**: Evaluates knee flexion depth and leg symmetry
    - Deep squat: ≤95° knee angle
    - Medium squat: 95-120° knee angle
    - Shallow squat: >120° knee angle
    - Asymmetry detection: max 12° difference between legs

2. **PushUpStrategy**: Evaluates elbow depth and back alignment
    - Excellent depth: ≥75° elbow angle
    - Good depth: 50-75° elbow angle
    - Shallow: <50° elbow angle

3. **JumpingJacksStrategy**: Evaluates arm and leg coordination
    - Closed position: Arms down, feet together
    - Open position: Arms up, feet wide
    - Full repetition: CLOSED → OPEN → CLOSED

### Repetition Counting

Each exercise uses a specialized RepCounter with state machine logic:

- **SquatRepCounter**: Requires 3-second calibration (90 frames standing upright)
- **PushUpRepCounter**: Two-state machine (UP/DOWN)
- **JumpingJackRepCounter**: Two-state machine (CLOSED/OPEN)

## Testing

***

The project includes comprehensive automated testing with **104 tests** achieving **68% overall code coverage**.

### Test Coverage Overview

| Package | Line Coverage | Tests |
|---------|---------------|-------|
| **strategy** | 88% | 13 tests |
| **model (RepCounters)** | 83% avg | 17 tests |
| **model (Domain)** | 74% | 35 tests |
| **utils** | 70% | 21 tests |
| **Integration** | 90% | 18 tests |

### Running Tests

Run all tests:
```bash
./gradlew test
```

Generate coverage report:
```bash
./gradlew test jacocoTestReport
```

View coverage report:
```bash
open build/reports/jacoco/test/html/index.html
```

See `TESTING.md` for detailed test specifications and coverage analysis.

## Architecture & Design

***

### Design Patterns

The application implements several design patterns following GRASP principles:

1. **Strategy Pattern**:
    - `Strategy` interface with concrete implementations for each exercise type
    - Allows dynamic algorithm selection for exercise evaluation
    - Classes: `SquatStrategy`, `PushUpStrategy`, `JumpingJacksStrategy`

2. **Factory Pattern**:
    - `StrategyFactory` creates appropriate strategy instances
    - Centralizes object creation logic

3. **Observer Pattern**:
    - `TrainerListener` interface for UI updates
    - Controllers observe `Trainer` state changes
    - Real-time feedback and rep count updates

4. **State Machine Pattern**:
    - RepCounters implement state machines for repetition detection
    - Example: SquatRepCounter states (AT_TOP, GOING_DOWN, AT_BOTTOM, GOING_UP)

### Key Components

**Model Layer**:
- `Exercise`: Represents a single exercise with strategies
- `Workout`: Collection of exercises in sequence
- `Trainer`: Orchestrates workout execution and coordinates components
- `ExerciseRepCounter`: Interface for repetition counting logic

**Strategy Layer**:
- Evaluates exercise form based on pose landmarks
- Returns `StrategyResult` with score, pass/fail, and feedback message

**Integration Layer**:
- `ImageDetection`: TCP client connecting to Python pose detection server
- `ImageProcessing`: Aggregates multiple strategy results into overall feedback
- `PoseFrame`: Contains landmark data from MediaPipe

**Controller Layer** (JavaFX):
- `WorkoutSelectionController`: Workout selection UI
- `WorkoutCreationController`: Custom workout creation UI
- `ExerciseLiveController`: Real-time exercise execution with camera feed
- `ExerciseSummaryController`: Post-exercise feedback display

### Technology Stack

**Frontend**:
- JavaFX 21 for user interface
- FXML for UI layout definitions
- CSS for styling

**Backend**:
- Java 21 for business logic
- Gradle 8.8 for build management
- JUnit 5 for testing

**Computer Vision**:
- Python 3.10 for pose detection
- MediaPipe for pose landmark detection
- OpenCV for image processing
- TCP socket communication between Java and Python

**Data Storage**:
- JSON files for exercises and workouts configuration
- No database required

## Configuration

***

### Exercises Configuration (`exercises.json`)

Defines available exercises with their evaluation strategies:

```json
{
  "exercises": [
    {
      "id": 0,
      "name": "Bodyweight squats",
      "strategies": ["SquatStrategy"],
      "description": "Lower body exercise focusing on quads and glutes"
    }
  ]
}
```

### Workouts Configuration (`workouts.json`)

Defines predefined workouts with exercise sequences:

```json
{
  "workouts": [
    {
      "id": 0,
      "name": "Leg Day",
      "exercises": [0],
      "description": "Lower body focused workout"
    }
  ]
}
```

To add new exercises or workouts, edit these JSON files and restart the application.

## Git Branching Strategy

***

The branching strategy for this project is the [GitHub-Flow](https://docs.github.com/en/get-started/using-github/github-flow) strategy.
It revolves around the `main` and `dev` branches.

- **main**: Contains stable, production-ready code
- **dev**: Integration branch for new features and fixes

### Workflow

1. Create a new feature branch from `dev`:
   ```bash
   git checkout dev
   git pull origin dev
   git checkout -b feature-#123
   ```

2. Make changes and commit with proper prefixes (see below)

3. Push feature branch and create Pull Request to `dev` (NOT `main`):
   ```bash
   git push origin feature-#123
   ```

4. After code review and approval, merge into `dev`

5. When `dev` is stable, merge to `main` for release

### Branch Naming Convention

Feature branches: `feature-#numberOfIssue`

Example: `feature-#42` (issue number)

### Commit Message Convention

Commits should always start with one of the following keywords:

- **ADD**: Used when new components are added
  ```
  ADD SquatStrategy for squat form evaluation
  ```

- **CHANGE**: Used when existing components are changed
  ```
  CHANGE AngleFinder to improve accuracy
  ```

- **REMOVE**: Used when components are removed
  ```
  REMOVE deprecated BendingLegsStrategy
  ```


### External Resources

- **[MediaPipe Pose Detection](https://google.github.io/mediapipe/solutions/pose.html)**: Documentation for pose landmark detection
- **[JavaFX Documentation](https://openjfx.io/)**: JavaFX 21 reference
- **[JUnit 5 User Guide](https://junit.org/junit5/docs/current/user-guide/)**: Testing framework documentation

## Troubleshooting

***

### Camera Not Detected

**Issue**: Application can't access camera

**Solution**:
- Ensure camera permissions are granted to the application
- Check if another application is using the camera
- Verify camera is properly connected (for external webcams)
- Restart the application

### Python Server Connection Failed

**Issue**: "Connection refused" error when starting application

**Solution**:
- Verify Python 3.10 is installed: `python3 --version`
- Check if virtual environment was created: `./gradlew createVenv`
- Manually start Python server for debugging:
  ```bash
  source venv/bin/activate  # On Windows: venv\Scripts\activate
  python src/main/python/PoseDetectionServer.py
  ```
- Check if port 65432 is available (not blocked by firewall)

### Low Frame Rate / Laggy Performance

**Issue**: Camera feed is slow or stuttering

**Solution**:
- Close other applications using camera/CPU
- Ensure good lighting for better pose detection
- Stand further from camera for better body visibility
- Reduce camera resolution in settings (if available)

### Exercises Not Loading

**Issue**: No exercises appear in selection screen

**Solution**:
- Verify `exercises.json` and `workouts.json` exist in `src/main/resources/data/`
- Check JSON syntax is valid (use JSON validator)
- Review application logs for parsing errors
- Restore default JSON files if corrupted

### Tests Failing

**Issue**: Tests fail when running `./gradlew test`

**Solution**:
- Ensure Java 21 is being used: `java -version`
- Clean build directory: `./gradlew clean`
- Rebuild project: `./gradlew build`
- Check if test resources are properly loaded

## Team

***

**Team Name**: Team 01 - San Marino

**Project**: AI Personal Trainer (PM3 Software Engineering Project)

**Institution**: ZHAW Zurich University of Applied Sciences

**Team Members**:
- Chiara Bär 
- Tillo Razzai 
- Remo Schori
- Philipp Margulis
- Johannes Lorenz
- Midas Dominguez


## License

***

This project was created as part of the PM3 Software Engineering course at ZHAW.
All rights reserved by Team 01 - San Marino.

## Acknowledgments

***

- **ZHAW Faculty**: For guidance on software engineering principles and design patterns
- **MediaPipe Team**: For the excellent pose detection library
- **JavaFX Community**: For comprehensive UI framework documentation
- **Course Instructors**: For feedback on domain modeling and architecture decisions

---

**Last Updated**: December 2025

**Version**: 1.0 (Final Release)

**Project Status**: ✅ Completed and Tested (104 tests, 68% coverage)