# Battlecode 2026: Team Viper X 🐍⚔️

Welcome to the official repository for **Team Viper X**. This repository contains our custom bot scaffold and logic built for the **MIT Battlecode 2026** competition.

## 🚀 Overview

Viper X is a highly adaptive, distributed multi-agent system designed to out-maneuver, out-resource, and out-smart opposing teams. Our architecture focuses on efficient pathfinding, decentralized communication, and dynamic role allocation.

### Core Features
* **Adaptive Micro:** Dynamic kiting and engagement logic based on local enemy density.
* **Macro Economics:** Optimized resource gathering and map control heuristics.
* **Robust Communication:** Low-bandwidth, high-impact radio signaling between units.
* **Fast Pathfinding:** Lightweight Bug2 / BFS implementation optimized for the Battlecode bytecode limits.

---

## 🛠️ Getting Started

### Prerequisites

Ensure you have the following installed on your local machine:
* **Java Development Kit (JDK):** Version 17 or higher.
* **Gradle:** (Optional) The scaffold includes a `./gradlew` wrapper.

### Installation

1. **Clone this repository** to your local machine:
   ```bash
   git clone https://github.com
   cd YOUR_REPO_NAME
   ```

2. **Build the project** to ensure all dependencies are downloaded:
   ```bash
   ./gradlew build
   ```

---

## 🎮 Running Matches

You can run matches via the command line or by using the official Battlecode client.

### Command Line
To run a match between your current bot (`viperx`) and a player template (e.g., `examplefuncsplayer`):
```bash
./gradlew run -PteamA=viperx -PteamB=examplefuncsplayer -Pmaps=DefaultMap
```

### Useful Gradle Tasks
* `./gradlew build` - Compiles the code and checks for errors.
* `./gradlew unpackClient` - Downloads and unpacks the visual client.
* `./gradlew listMaps` - Lists all available maps for the current game season.

---

## 📂 Repository Structure

```text
├── src/
│   └── viperx/
│       ├── RobotPlayer.java      # Main entry point required by Battlecode
│       ├── Navigation.java       # Pathfinding and movement algorithms
│       ├── Comm.java             # Radio and communication protocols
│       └── units/                # Unit-specific logic (Soldiers, Archons, etc.)
├── build.gradle                  # Gradle configuration
└── README.md                     # This file
```

---

## 🏆 Tournament Strategy & Roadmap

Our development milestones for the tournament phases:
- [x] **Sprint:** Basic movement, resource collection, and safety-first micro.
- [ ] **International:** Implementation of advanced offensive strategies and rush detection.
- [ ] **Finals:** Deep optimization of bytecode usage and flawless macro play.

---

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.
