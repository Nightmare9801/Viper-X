package ViperX;

import battlecode.common.*;

import java.util.Comparator;
import java.util.PriorityQueue;
import java.util.Random;

import static ViperX.PathFind.bug2;

enum Type {
    BUILDER,
    SCOUT,
    RESOURCER,
    LINEFOLLOWER,
}

public class Soldier {

    static boolean onMission = false;
    static MapLocation[] attackLoc = new MapLocation[3];
    static boolean[] visitedLoc = new boolean[3];
    static int o = 0;
    static int s = 0;

    public boolean xOry = false;

    static Sector[] sectors = null;

    static MapInfo currRuin = null;

    static MapLocation currTarget;

    static final Random rng = new Random(6147);

    static Type soldierType = Type.BUILDER;
    static boolean typeSetFlag = false;

    static boolean fullDone = false;

    private static boolean[][] visitedLocations;  // Use a boolean array to track visited locations
    private static int mapWidth;
    private static int mapHeight;

    static final Direction[] directions = {
            Direction.NORTH,
            Direction.NORTHEAST,
            Direction.EAST,
            Direction.SOUTHEAST,
            Direction.SOUTH,
            Direction.SOUTHWEST,
            Direction.WEST,
            Direction.NORTHWEST,
    };

    public static void runSoldier(RobotController rc) throws GameActionException {

        if ( sectors == null ) {
            sectors = new Sector[225];
            /*for (int x = 0; x < rc.getMapWidth(); x++) {
                for(int y = 0; y < rc.getMapHeight(); y++) {
                    sectors[15 * (x >> 2) + (y >> 2)] = new Sector(false, (short) 0, false);
                }
            }*/
            Exploration.start(rc);
        }

        Exploration.updateVisited(rc);

        mapHeight = rc.getMapHeight();
        mapWidth = rc.getMapWidth();

        if (Utils.detectedTowers[0] == null) {
            Utils.senseTowers(rc);
        }
        if (!onMission) {
            Message[] msgs = rc.readMessages(-1);
            //System.out.println("Turning on on Mission");
            for(Message msg : msgs) {
                int z = msg.getBytes();
                if((z & 0b100) == 0b100){
                    System.out.println("Moving towards target !!!!!!!!!!!!!!!!!!!!!!");
                    int x = (z >> 26) & 0b111111;
                    int y = (z >> 20) & 0b111111;
                    System.out.println("x : "+ x + " y: "+ y);
                    attackLoc[s] = new MapLocation(x, y);
                    //System.out.println("Turning on on Mission");
                    onMission = true;
                    System.out.println(onMission);
                    s++;
                }
            }
        }

        if (!typeSetFlag) {
            for(Message msg : rc.readMessages(-1)) {
                if(msg.getBytes() == 0b1 << 24) {
                    typeSetFlag = true;
                } else if (msg.getBytes() == 0b1 << 23) {
                    typeSetFlag = true;
                    soldierType = Type.RESOURCER;
                } if (msg.getBytes() == 0b1 << 22) {
                    typeSetFlag = true;
                    soldierType = Type.LINEFOLLOWER;
                }
            }
        }

        if(onMission) {
            //System.out.println("On Mission !!!!!!!!!!");
            boolean withinRange = isWithinRange(rc);

            if(!onMission) {
                return;
            }

            attack(rc, withinRange);

        } else {
            switch (soldierType) {
                case Type.BUILDER -> {
                    boolean hasAttacked = builder(rc);
                    if (!hasAttacked) {
                        for(MapInfo info : rc.senseNearbyMapInfos()) {
                            if(info.getPaint() == PaintType.EMPTY && !info.hasRuin() && !info.isWall()) {
                                MapLocation loc = info.getMapLocation();
                                if(rc.canAttack(loc)) {
                                    rc.attack(loc, typePaint(loc));
                                    return;
                                }
                            }
                        }
                    }

                    /*if ((rc.getRoundNum() & 0b111) == 0) {
                        updateSectors(rc);
                    }*/

                    return;
                }
                case Type.RESOURCER -> {
                    builder(rc);
                    resourcer(rc);
                    Utils.senseTowers(rc);
                    return;
                }
                case Type.LINEFOLLOWER -> {
                    if ( (rc.getRoundNum() & 0b111) == 0 ){
                        builder(rc);
                    }
                    paintAlongLine(rc);
                    Utils.senseTowers(rc);
                    return;
                }
            }

            Utils.senseTowers(rc);
        }
    }

    private static void paintAlongLine(RobotController rc) throws GameActionException {
        MapLocation currLoc = rc.getLocation();

        if (rc.getPaint() < 20) {
            Utils.withdrawPaint(rc, 150);
            if (rc.getPaint() < 20) {
                Utils.withdrawPaintMicro(rc, 150);
            }
            while (!rc.getLocation().equals(currLoc)) {
                        /*Direction dir = PathFind.bugNavigate(rc.getLocation(), loc, rc);
                        if (dir != null && rc.canMove(dir)) {
                            rc.move(dir);
                        }*/
                bug2(rc, currLoc);
            }
        }
        // Lightweight queue and visited tracking using arrays
        Queue<MapLocation> queue = new Queue<>(rc.getMapHeight() * rc.getMapWidth()); // Fixed capacity for simplicity
        DynamicArray<MapLocation> visited = new DynamicArray<>(rc.getMapHeight() * rc.getMapWidth());

        // Add the initial location to the queue
        MapLocation start = rc.getLocation();
        queue.enqueue(start);
        visited.add(start);

        while (!queue.isEmpty()) {
            MapLocation current = queue.dequeue();

            // Paint the current location if necessary
            if (rc.canSenseLocation(current)) {
                PaintType paint = rc.senseMapInfo(current).getPaint();
                if (paint == PaintType.EMPTY || paint == PaintType.ENEMY_PRIMARY || paint == PaintType.ENEMY_SECONDARY) {
                    attackBasedOnPaint(rc, current);
                }
            }

            // Explore adjacent locations
            for (Direction dir : Direction.values()) {
                MapLocation adjacent = current.add(dir);

                // Skip if already visited
                boolean alreadyVisited = false;
                for (int i = 0; i < visited.getSize(); i++) {
                    if (visited.get(i).equals(adjacent)) {
                        alreadyVisited = true;
                        break;
                    }
                }
                if (alreadyVisited) continue;

                // Check if the location is valid and not enemy-painted
                if (rc.canSenseLocation(adjacent)) {
                    PaintType paint = rc.senseMapInfo(adjacent).getPaint();
                    if (paint == PaintType.ENEMY_PRIMARY || paint == PaintType.ENEMY_SECONDARY) {
                        continue;
                    }

                    // Add the location to the queue and visited list
                    queue.enqueue(adjacent);
                    visited.add(adjacent);

                    // Attempt to move towards the location
                    if (rc.canMove(dir)) {
                        rc.move(dir);
                    }
                }
            }
        }

        // Mark the painting task as completed
        fullDone = true;
    }

    public static void updateSectors(RobotController rc) throws GameActionException {
        for (MapInfo info : rc.senseNearbyMapInfos()) {
            MapLocation loc = info.getMapLocation();
            int i = 15 * (loc.x >> 2) + loc.y;
            if (sectors[i] != null) {
                sectors[i].update(rc, info);
            } else {
                sectors[i] = new Sector(false, (short)0, true);
                sectors[i].update(rc, info);
            }
        }
    }

    private static void attackBasedOnPaint(RobotController rc, MapLocation loc) throws GameActionException {
        boolean colorToBePainted = typePaint(loc);

        PaintType paintType = rc.senseMapInfo(loc).getPaint();
        if (paintType == PaintType.EMPTY ||
                (paintType == PaintType.ALLY_SECONDARY && !colorToBePainted) ||
                (paintType == PaintType.ALLY_PRIMARY && colorToBePainted)) {

            // Perform attack if the tile matches the paint pattern
            if (rc.canAttack(loc)) {
                rc.attack(loc, colorToBePainted);
                rc.setIndicatorString(loc.toString() + " : " + colorToBePainted);
            }
        }
    }

    private static void resourcer(RobotController rc) throws GameActionException {
        //rc.setIndicatorString("TYPE : RESOURCER");
        for (MapInfo info : rc.senseNearbyMapInfos()) {
            MapLocation loc = info.getMapLocation();
            // Check if it's part of the valid pattern
            if (((loc.x - 2) & 0b11) != 0 || ((loc.y - 2) & 0b11) != 0) continue;

            // Check if it can mark the pattern and if it's not the pattern center
            if (rc.canMarkResourcePattern(loc) && !info.isResourcePatternCenter()) {

                // Navigate towards the target location
                if (!rc.getLocation().equals(loc)) {
                    /*Direction dir;
                    while ((dir = PathFind.bugNavigate(rc.getLocation(), loc, rc)) != null) {
                        if (rc.canMove(dir)) {
                            rc.move(dir);
                        }
                    }*/
                    bug2(rc, loc);
                }

                int centerX = loc.x;
                int centerY = loc.y;

                // Efficiently manage paint withdrawal and navigation
                if (rc.getPaint() < 20) {
                    Utils.withdrawPaint(rc, 150);
                    if (rc.getPaint() < 20) {
                        Utils.withdrawPaintMicro(rc, 150);
                    }
                    while (!rc.getLocation().equals(loc)) {
                        /*Direction dir = PathFind.bugNavigate(rc.getLocation(), loc, rc);
                        if (dir != null && rc.canMove(dir)) {
                            rc.move(dir);
                        }*/
                        bug2(rc, loc);
                        Exploration.updateVisited(rc);
                    }
                }

                // Iterate over nearby map infos and check the pattern
                for (MapInfo patternTile : rc.senseNearbyMapInfos(loc, 8)) {
                    MapLocation cLoc = patternTile.getMapLocation();
                    attackBasedOnPaint(rc, cLoc);
                }

                // Complete the pattern once it's ready
                if (rc.canCompleteResourcePattern(loc)) {
                    rc.completeResourcePattern(loc);
                    return;
                }
            }
        }
    }

    public static boolean builder(RobotController rc) throws GameActionException {
        buildTowerIfPossible(rc);
        MapLocation currentLocation = rc.getLocation();

        // Move and attack randomly if no ruin is available
        // Attack logic
        RobotInfo[] enemyRobots = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        if (enemyRobots.length != 0) {

            for (RobotInfo enemyRobot : enemyRobots) {
                MapLocation loc = enemyRobot.getLocation();
                if (rc.senseMapInfo(loc).hasRuin() && rc.canAttack(loc)) {
                    rc.attack(loc);
                    break;
                }
            }
        } else {
            if (currRuin == null) {
                MapLocation loc = Exploration.findNearestFrontier(rc);
                if (loc != null) {
                    rc.setIndicatorString(loc.toString());
                }
                if (loc != null) {
                    //Exploration.moveToLocation(rc, loc);
                    bug2(rc, loc);
                } else {
                    Direction dir = directions[rng.nextInt(8)];
                    if (rc.canMove(dir)) {
                        rc.move(dir);
                    }
                }
            } else {
                Direction dir = directions[rng.nextInt(8)];
                if (rc.canMove(dir)) {
                    rc.move(dir);
                }
            }
            Exploration.updateVisited(rc);
        }

        MapLocation currLoc = rc.getLocation();
        MapInfo currentTile = rc.senseMapInfo(currLoc);
        if (!currentTile.getPaint().isAlly() && rc.canAttack(currLoc)) {
            rc.attack(currLoc, typePaint(currLoc));
            return true;
        }
        return false;
    }

    private static MapLocation getNextTarget(RobotController rc) throws GameActionException {
        double highestPriority = -9999;
        MapLocation currentLocation = rc.getLocation();
        MapLocation targetLoc = null;

        for ( int i = 0; i < 225; i++ ) {
            if (sectors[i] != null) {
                double priority = sectors[i].getEmptyPaint() * 30 + (sectors[i].hasVisited() ? -30 : +60);
                MapLocation loc = new MapLocation((i / 15) << 2, (i % 15) << 2);
                if (currentLocation.distanceSquaredTo(loc) != 0) {
                    priority /= currentLocation.distanceSquaredTo(loc);
                }

                System.out.println("Priority: " + priority + "ID : " + rc.getID());

                if (currentLocation.equals(loc)) {
                    continue;
                }

                if (rc.canSenseLocation(loc) && !rc.senseMapInfo(loc).isPassable()) {
                    continue;
                }

                if (priority > highestPriority) {
                    highestPriority = priority;
                    targetLoc = loc;
                }
            }
        }
        return targetLoc;
    }

    // Method to find the nearest unvisited location using A* inspired approach
    private static MapLocation findNearestUnvisitedLocation(MapLocation currentLocation) throws GameActionException {
        // Priority queue to explore locations based on their Manhattan distance and exploration status
        PriorityQueue<MapLocation> priorityQueue = new PriorityQueue<>(new Comparator<>() {
            @Override
            public int compare(MapLocation loc1, MapLocation loc2) {
                // Compare based on Manhattan distance and whether the location is unexplored
                int dist1 = currentLocation.distanceSquaredTo(loc1);
                int dist2 = currentLocation.distanceSquaredTo(loc2);
                return Integer.compare(dist1, dist2);
            }
        });

        // Add the current location to the priority queue
        priorityQueue.add(currentLocation);

        // Explore neighbors
        while (!priorityQueue.isEmpty()) {
            MapLocation current = priorityQueue.poll();

            // Explore neighbors in 4 cardinal directions (up, down, left, right)
            for (Direction dir : Direction.values()) {
                MapLocation neighbor = current.add(dir);

                // Ensure the neighbor is within bounds
                if (neighbor.x >= 0 && neighbor.x < mapWidth && neighbor.y >= 0 && neighbor.y < mapHeight) {
                    // If it's unexplored, prioritize it for future exploration
                    if (!visitedLocations[neighbor.x][neighbor.y]) {
                        return neighbor;
                    }

                    // Add the neighbor to the priority queue for further exploration
                    priorityQueue.add(neighbor);
                }
            }
        }

        return null;  // No unvisited location found
    }

    // Helper method to move towards a target location
    private static void moveTowardsLocation(RobotController rc, MapLocation currentLocation, MapLocation targetLocation) throws GameActionException {
        // Calculate direction towards the target
        Direction dir = currentLocation.directionTo(targetLocation);

        // If the robot can move in that direction, move towards the target
        if (rc.canMove(dir)) {
            rc.move(dir);
        } else {
            // If the robot can't move in the exact direction, try adjacent directions
            for (Direction adjDir : Direction.values()) {
                if (rc.canMove(adjDir)) {
                    rc.move(adjDir);
                    break;  // Move in the first available direction
                }
            }
        }

        // Mark the location as visited
        visitedLocations[currentLocation.x][currentLocation.y] = true;
    }

    public static boolean typePaint(MapLocation loc) {
        if((loc.x & 0b11) == 0 && (loc.y & 0b11) == 0) {
            return true;
        } else if(((loc.x - 1) & 0b11) == 0 && (loc.y & 0b11) == 0) {
            return true;
        } else if(((loc.x - 3) & 0b11) == 0 && (loc.y & 0b11) == 0) {
            return true;
        } if((loc.x & 0b11) == 0 && ((loc.y - 1) & 0b11) == 0) {
            return true;
        } else if((loc.x & 0b11) == 0 && ((loc.y - 3) & 0b11) == 0) {
            return true;
        } else if(((loc.x - 2) & 0b11) == 0 && ((loc.y - 2) & 0b11) == 0) {
            return true;
        }
        return false;
    }

    private static void buildTowerIfPossible(RobotController rc) throws GameActionException {
        MapLocation currentLocation = rc.getLocation();
        MapLocation[] nearbyRuins = rc.senseNearbyRuins(-1);

        if (currRuin == null || (rc.canSenseLocation(currRuin.getMapLocation()) && rc.senseRobotAtLocation(currRuin.getMapLocation()) != null)) {
            // Search for a nearby ruin that does not already have a tower built
            double bestScoreD = Double.NEGATIVE_INFINITY;
            for (MapLocation ruinLoc : nearbyRuins) {

                boolean towerNearby = rc.senseRobotAtLocation(ruinLoc) != null && rc.senseRobotAtLocation(ruinLoc).getTeam().equals(rc.getTeam());

                // Check if the area to be marked has enemy paint
                boolean hasEnemyPaint = false;
                MapInfo[] patternArea = rc.senseNearbyMapInfos(ruinLoc, 8); // Sense tiles around the target location

                for (MapInfo tile : patternArea) {
                    if (tile.getPaint() == PaintType.ENEMY_PRIMARY || tile.getPaint() == PaintType.ENEMY_SECONDARY) {
                        hasEnemyPaint = true;
                        break;
                    }
                }

                // Handle the case where enemy paint is found
                if (hasEnemyPaint) {
                    System.out.println("Enemy paint detected near the ruin at " + ruinLoc);
                    // Placeholder for alternative action when enemy paint is found
                    handleEnemyPaint(rc, ruinLoc, patternArea);
                }

                boolean isSoldierNearby = false;

                for(MapInfo info : rc.senseNearbyMapInfos(ruinLoc, 8)) {
                    MapLocation loc = info.getMapLocation();
                    if(rc.senseRobotAtLocation(loc) != null && rc.senseRobotAtLocation(loc).getTeam().equals(rc.getTeam())) {
                        isSoldierNearby = true;
                        break;
                    }
                }

                if (!towerNearby && !hasEnemyPaint && !isSoldierNearby) {
                    currRuin = rc.senseMapInfo(ruinLoc);
                    break;
                }
            }
        }

        if (currRuin != null) {
            if(!rc.canSenseLocation(currRuin.getMapLocation())) {
                /*Direction dir = PathFind.bugNavigate(rc.getLocation(), currRuin.getMapLocation(), rc);
                if (dir != null && rc.canMove(dir)) {
                    rc.move(dir);
                } else if(dir == null) {
                    currRuin = null;
                }*/
                bug2(rc, currRuin.getMapLocation());
            } else {
                buildTower(rc, currentLocation);
            }
        }
    }

    private static void buildTower(RobotController rc, MapLocation currentLocation) throws GameActionException {
        MapLocation targetLoc = currRuin.getMapLocation();
        Direction dir = currentLocation.directionTo(targetLoc);

        // Move towards the ruin
        if (rc.canMove(dir)) {
            rc.move(dir);
        }

        // Check if the area to be marked has enemy paint
        boolean hasEnemyPaint = false;
        MapInfo[] patternArea = rc.senseNearbyMapInfos(targetLoc, 8); // Sense tiles around the target location

        for (MapInfo tile : patternArea) {
            if (tile.getPaint() == PaintType.ENEMY_PRIMARY || tile.getPaint() == PaintType.ENEMY_SECONDARY) {
                hasEnemyPaint = true;
                break;
            }
        }

        // Handle the case where enemy paint is found
        if (hasEnemyPaint) {
            System.out.println("Enemy paint detected near the ruin at " + targetLoc);
            // Placeholder for alternative action when enemy paint is found
            handleEnemyPaint(rc, targetLoc, patternArea);
        }

        // Dynamically determine the type of tower to build based on the ratio
        UnitType towerType = getTowerType(rc);

        // Mark the tower pattern if not already marked
        MapLocation shouldBeMarked = currRuin.getMapLocation().subtract(dir);
        if (rc.senseMapInfo(shouldBeMarked).getMark() == PaintType.EMPTY
                && rc.canMarkTowerPattern(towerType, targetLoc)) {
            rc.markTowerPattern(towerType, targetLoc);
            System.out.println("Trying to build a " + towerType.name() + " at " + targetLoc);
        }

        // Fill in any spots in the pattern with the appropriate paint
        for (MapInfo patternTile : rc.senseNearbyMapInfos(targetLoc, 8)) {
            if (patternTile.getMark() != patternTile.getPaint() && patternTile.getMark() != PaintType.EMPTY) {
                boolean useSecondaryColor = patternTile.getMark() == PaintType.ALLY_SECONDARY;
                if (rc.canAttack(patternTile.getMapLocation())) {
                    rc.attack(patternTile.getMapLocation(), useSecondaryColor);
                }
            }
        }

        // Complete the tower if the pattern is ready
        if (rc.canCompleteTowerPattern(towerType, targetLoc)) {
            rc.completeTowerPattern(towerType, targetLoc);
            rc.setTimelineMarker("Built a " + towerType.name(), 0, 255, 0);
            currRuin = null;
        }
    }

    private static double getScore(RobotController rc, MapLocation ruinLoc) {
        int currentRound = rc.getRoundNum();
        int totalRounds = 2000;

        // Simple linear interpolation to determine priority
        int centerX = rc.getMapWidth() >> 1;
        int centerY = rc.getMapHeight() >> 1;
        int centerDist = ruinLoc.distanceSquaredTo(new MapLocation(centerX, centerY));
        int maxDist = Math.max(centerX * centerX + centerY * centerY, 1); // Prevent division by zero

        // Compute priority score: 0 = prefer away from center, 1 = prefer center
        double centerWeight = (double) currentRound / totalRounds;
        return centerWeight * (maxDist - centerDist) + (1 - centerWeight) * centerDist;
    }

    private static void handleEnemyPaint(RobotController rc, MapLocation targetLoc, MapInfo[] patternArea) throws GameActionException {
        RobotInfo[] allyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
        int msg = (targetLoc.x << 26) | (targetLoc.y << 20) | 0b1000;
        for (RobotInfo ally : allyRobots) {
            if (rc.canSendMessage(ally.location, msg)) {
                rc.sendMessage(ally.location, msg);
            }
        }
    }

    /**
     * Determines the tower type to build based on the desired 3:2:1 ratio.
     */
    /*private static UnitType getTowerType(RobotController rc) {
        int totalTowers = rc.getNumberTowers();

        totalTowers -= 1;
        if (totalTowers % 6 < 3) {
            return UnitType.LEVEL_ONE_MONEY_TOWER;
        } else if (totalTowers % 6 < 5) {
            return UnitType.LEVEL_ONE_DEFENSE_TOWER;
        } else {
            return UnitType.LEVEL_ONE_PAINT_TOWER;
        }
    }*/


    private static UnitType getTowerType(RobotController rc) {
        int gameRound = rc.getRoundNum();
        int totalRounds = 2000;

        // Define game phases
        boolean isEarlyGame = gameRound < totalRounds / 3;
        boolean isLateGame = gameRound > 2 * totalRounds / 3;

        // Ratios for tower types
        double moneyRatio = 0.6; // Money towers are always prioritized
        double defenseRatio = isLateGame ? 0.3 : 0.1; // Defense towers prioritized more in late game
        double paintRatio = isEarlyGame ? 0.3 : 0.1; // Paint towers prioritized more in early game

        // Normalize ratios
        double totalRatio = moneyRatio + defenseRatio + paintRatio;
        moneyRatio /= totalRatio;
        defenseRatio /= totalRatio;

        // Generate a random value to determine the tower type
        double randomValue = Math.random();

        if (randomValue < moneyRatio) {
            return UnitType.LEVEL_ONE_MONEY_TOWER; // Money tower
        } else if (randomValue < moneyRatio + defenseRatio) {
            return UnitType.LEVEL_ONE_DEFENSE_TOWER; // Defense tower
        } else {
            return UnitType.LEVEL_ONE_PAINT_TOWER; // Paint tower
        }
    }

    private static void attack(RobotController rc, boolean withinRange) throws GameActionException {
        if (withinRange) {
            while (rc.senseRobotAtLocation(attackLoc[o]) != null &&
                    rc.senseRobotAtLocation(attackLoc[o]).getTeam().equals(rc.getTeam().opponent())) {
                attack(rc, attackLoc[o]);
            }

            if (rc.senseRobotAtLocation(attackLoc[o]) == null ||
                    !rc.senseRobotAtLocation(attackLoc[o]).getTeam().equals(rc.getTeam().opponent())) {
                if (o < 2) {
                    o++;
                } else {
                    System.out.println("Mission completed.");
                    onMission = false;
                }
            } else {
                bug2(rc, attackLoc[o]);
            }
        } else {
            PathFind.bug2WithFailureWithRuins(rc, attackLoc[o]);
        }
    }

    private static boolean isWithinRange(RobotController rc) throws GameActionException {
        MapLocation[] ruins = rc.senseNearbyRuins(8);
        boolean withinRange = false;

        for (MapLocation loc : ruins) {
            if (!rc.canSenseLocation(loc)) continue;

            if (loc.equals(attackLoc[o])) {
                if (rc.senseRobotAtLocation(attackLoc[o]) != null &&
                        rc.senseRobotAtLocation(attackLoc[o]).getTeam().equals(rc.getTeam().opponent())) {
                    withinRange = true;
                } else {
                    if (o < 2) {
                        visitedLoc[o] = true;
                        o++;
                    } else {
                        System.out.println("Mission completed.");
                        onMission = false;
                    }
                }
                break;
            } else if (rc.senseRobotAtLocation(loc) != null &&
                    rc.senseRobotAtLocation(loc).getTeam().equals(rc.getTeam().opponent())) {
                currTarget = loc;
                while (rc.senseRobotAtLocation(currTarget) != null &&
                        rc.senseRobotAtLocation(currTarget).getTeam().equals(rc.getTeam().opponent())) {
                    attack(rc, currTarget);
                }

                if (rc.senseRobotAtLocation(currTarget) == null ||
                        !rc.senseRobotAtLocation(currTarget).getTeam().equals(rc.getTeam().opponent())) {
                    currTarget = null;
                } else {
                    bug2(rc, currTarget);
                }
            }
        }

        return withinRange;
    }

    public static void attack(RobotController rc, MapLocation targetEnemyRuin) throws GameActionException {
        int dsquared = rc.getLocation().distanceSquaredTo(targetEnemyRuin);

        if (dsquared <= 8) {
            if (rc.canAttack(targetEnemyRuin)) {
                rc.attack(targetEnemyRuin);
            }

            Direction dir = rc.getLocation().directionTo(targetEnemyRuin).opposite();

            if (rc.canMove(dir)) {
                rc.move(dir);
            } else if (rc.canMove(dir.rotateLeft())) {
                rc.move(dir.rotateLeft());
            } else if (rc.canMove(dir.rotateRight())) {
                rc.move(dir.rotateRight());
            }
        } else {
            boolean moved = false;

            for (Direction d : directions) {
                MapLocation nextLoc = rc.getLocation().add(d);

                if (nextLoc.distanceSquaredTo(targetEnemyRuin) <= 8 && rc.canMove(d)) {
                    rc.move(d);
                    moved = true;
                    break;
                }
            }

            if (!moved) {
                bug2(rc, targetEnemyRuin);
            }

            if (rc.canAttack(targetEnemyRuin)) {
                rc.attack(targetEnemyRuin);
            }
        }
    }

}
