package LastSubmission;

import battlecode.common.*;

import java.util.Random;

public class Soldier {

    static boolean onMission = false;
    static MapLocation[] attackLoc = new MapLocation[3];
    static boolean[] visitedLoc = new boolean[3];
    static int o = 0;
    static int s = 0;

    static MapInfo currRuin = null;

    static MapLocation currTarget;

    static final Random rng = new Random(6147);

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
        if(!onMission) {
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

        if(onMission) {
            //System.out.println("On Mission !!!!!!!!!!");
            boolean withinRange = isWithinRange(rc);

            attack(rc, withinRange);

        } else {
            //System.out.println(onMission + " Somehow off mission");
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
                Direction dir = directions[rng.nextInt(directions.length)];
                MapLocation nextLoc = currentLocation.add(dir);
                if (rc.canMove(dir)) {
                    rc.move(dir);
                }
            }

            // Try to paint beneath us as we walk to avoid paint penalties
            // Avoid wasting paint by re-painting ally tiles
            //boolean hasAttcked = false;
            MapLocation currLoc = rc.getLocation();
            MapInfo currentTile = rc.senseMapInfo(currLoc);
            if (!currentTile.getPaint().isAlly() && rc.canAttack(currLoc)) {
                rc.attack(currLoc);
                //hasAttcked = true;
            }

            /*if(!hasAttcked) {
                for(MapInfo info : rc.senseNearbyMapInfos()) {
                    if(info.getPaint() == PaintType.EMPTY && !info.hasRuin() && !info.isWall()) {
                        MapLocation loc = info.getMapLocation();
                        if(rc.canAttack(loc)) {
                            rc.attack(loc);
                        }
                    }
                }
            }*/
        }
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
                Direction dir = PathFind.bugNavigate(rc.getLocation(), currRuin.getMapLocation(), rc);
                if (rc.canMove(dir)) {
                    rc.move(dir);
                }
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
    private static UnitType getTowerType(RobotController rc) {
        int totalTowers = rc.getNumberTowers();

        totalTowers -= 1;
        if (totalTowers % 6 < 3) {
            return UnitType.LEVEL_ONE_MONEY_TOWER;
        } else if (totalTowers % 6 < 5) {
            return UnitType.LEVEL_ONE_DEFENSE_TOWER;
        } else {
            return UnitType.LEVEL_ONE_PAINT_TOWER;
        }
    }

    /*
    private static UnitType getTowerType(RobotController rc) {
        int totalTowers = rc.getNumberTowers();
        int gameRound = rc.getRoundNum();
        int totalRounds = 2000;

        // Define game phases
        boolean isEarlyGame = gameRound < totalRounds / 3;
        boolean isLateGame = gameRound > 2 * totalRounds / 3;

        // Ratios for tower types
        double moneyRatio = 0.5; // Money towers are always prioritized
        double defenseRatio = isLateGame ? 0.4 : 0.2; // Defense towers prioritized more in late game
        double paintRatio = isEarlyGame ? 0.3 : 0.1; // Paint towers prioritized more in early game

        // Normalize ratios
        double totalRatio = moneyRatio + defenseRatio + paintRatio;
        moneyRatio /= totalRatio;
        defenseRatio /= totalRatio;
        paintRatio /= totalRatio;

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
     */

    private static void attack(RobotController rc, boolean withinRange) throws GameActionException {
        if (withinRange) {
            boolean isAttackeable = true;
            while(isAttackeable && rc.senseRobotAtLocation(attackLoc[o]) != null && rc.senseRobotAtLocation(attackLoc[o]).getTeam().equals(rc.getTeam().opponent())){
                if (rc.canAttack(attackLoc[o])) {
                    System.out.println("Attacking " + attackLoc[o]);
                    rc.attack(attackLoc[o]);
                } else {
                    isAttackeable = false;
                }
            }

            if(!rc.senseRobotAtLocation(attackLoc[o]).getTeam().equals(rc.getTeam().opponent())) {
                if(o < 2) {
                    o++;
                } else {
                    System.out.println("Setting of Mission.");
                    onMission = false;
                }
            } else {
                Direction dir = PathFind.bugNavigate(rc.getLocation(), attackLoc[o], rc);
                if(dir != null && rc.canMove(dir)) {
                    rc.move(dir);
                    rc.mark(rc.getLocation().add(dir), false);
                } else {
                    Direction moveDir = rc.getLocation().directionTo(attackLoc[o]);
                    if (rc.canMove(moveDir)) {
                        rc.move(moveDir);
                        rc.mark(rc.getLocation().add(moveDir), false);
                    } else {
                        System.out.println("Cannot move towards " + attackLoc[o] + " directly.");
                    }
                }
            }
        } else {
            Direction dir = PathFind.bugNavigate(rc.getLocation(), attackLoc[o], rc);
            if(dir != null && rc.canMove(dir)) {
                rc.move(dir);
            } else {
                Direction moveDir = rc.getLocation().directionTo(attackLoc[o]);
                if (rc.canMove(moveDir)) {
                    rc.move(moveDir);
                    rc.mark(rc.getLocation().add(moveDir), false);
                } else {
                    System.out.println("Cannot move towards " + attackLoc[o] + " directly.");
                }
            }
        }
    }

    private static boolean isWithinRange(RobotController rc) throws GameActionException {
        //System.out.println("On Mission !!!!!!!!!!");
        MapInfo[] infos = rc.senseNearbyMapInfos();
        boolean withinRange = false;
        for(MapInfo info : infos) {
            MapLocation loc = info.getMapLocation();
            if(loc.equals(attackLoc[o])) {
                if(info.hasRuin() && rc.senseRobotAtLocation(attackLoc[o]) != null && rc.senseRobotAtLocation(attackLoc[o]).getTeam().equals(rc.getTeam().opponent())) {
                    withinRange = true;
                } else {
                    if(o < 2) {
                        visitedLoc[o] = true;
                        o++;
                    } else {
                        System.out.println("Setting of Mission.");
                        onMission = false;
                    }
                }
                break;
            } else if (info.hasRuin() && rc.canSenseLocation(loc) && rc.senseRobotAtLocation(loc) != null && rc.senseRobotAtLocation(loc).getTeam().equals(rc.getTeam().opponent())) {
                currTarget = loc;
                boolean isAttackeable = true;
                while(isAttackeable && rc.senseRobotAtLocation(currTarget) != null && rc.senseRobotAtLocation(currTarget).getTeam().equals(rc.getTeam().opponent())){
                    if (rc.canAttack(currTarget)) {
                        System.out.println("Attacking " + currTarget);
                        rc.attack(currTarget);
                    } else {
                        isAttackeable = false;
                    }
                }

                if(rc.canSenseLocation(currTarget) && rc.senseRobotAtLocation(currTarget) == null) {
                    currTarget = null;
                } else if(!rc.senseRobotAtLocation(currTarget).getTeam().equals(rc.getTeam().opponent())) {
                    currTarget = null;
                } else {
                    Direction dir = PathFind.bugNavigate(rc.getLocation(), currTarget, rc);
                    if(dir != null && rc.canMove(dir)) {
                        rc.move(dir);
                    } else {
                        Direction moveDir = rc.getLocation().directionTo(currTarget);
                        if (rc.canMove(moveDir)) {
                            rc.move(moveDir);
                        } else {
                            System.out.println("Cannot move towards " + currTarget + " directly.");
                        }
                    }
                }
            }
        }
        return withinRange;
    }
}
