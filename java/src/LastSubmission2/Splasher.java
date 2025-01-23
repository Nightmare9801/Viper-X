package LastSubmission2;

import battlecode.common.*;
import java.util.Random;

import static ViperX.PathFind.bug2;

public class Splasher {

    static MapLocation currTarget = null;
    static boolean onMission = false;
    static MapLocation[] attackLoc = new MapLocation[3];
    static boolean[] visitedLoc = new boolean[3];
    static int targetIndex = 0;
    static int attackCount = 0;

    static boolean[][] visited = null;
    static final Random rng = new Random(6147);

    static MapLocation[] detectedTowers = new MapLocation[144];
    static int head = 0;

    /** Array containing all possible movement directions. */
    static final Direction[] directions = {
            Direction.NORTH, Direction.NORTHEAST, Direction.EAST,
            Direction.SOUTHEAST, Direction.SOUTH, Direction.SOUTHWEST,
            Direction.WEST, Direction.NORTHWEST,
    };

    static Direction lastVisited = null;

    public static void runSplashers(RobotController rc) throws GameActionException {
        if (visited == null) {
            visited = new boolean[rc.getMapWidth()][rc.getMapHeight()];
            Exploration.start(rc);
        }

        if (!onMission) {
            processMessages(rc);
        }

        if (onMission) {
            executeMission(rc);
        } else {
            exploreAndAttack(rc);
        }

        senseTowers(rc);
    }

    private static void processMessages(RobotController rc) throws GameActionException {
        Message[] msgs = rc.readMessages(-1);
        for (Message msg : msgs) {
            int encodedData = msg.getBytes();
            if ((encodedData & 0b100) == 0b100) {
                int x = (encodedData >> 26) & 0b111111;
                int y = (encodedData >> 20) & 0b111111;
                if (attackCount < attackLoc.length) {
                    attackLoc[attackCount] = new MapLocation(x, y);
                    attackCount++;
                }
            }
        }
        //onMission = attackCount > 0;
    }

    private static void executeMission(RobotController rc) throws GameActionException {
        boolean withinRange = isWithinRange(rc);
        attack(rc, withinRange);
    }

    private static void exploreAndAttack(RobotController rc) throws GameActionException {
        boolean moved = false;

        /*for (RobotInfo enemy : rc.senseNearbyRobots()) {
            if (enemy.getTeam().equals(rc.getTeam().opponent())) {
                currTarget = enemy.getLocation();
                attackAndMoveTowards(rc, currTarget);
                moved = true;
                break;
            }
        }*/

        if (rc.getPaint() < 51) {
            withdrawPaintMicro(rc, 250);
        }

        if (rc.getPaint() > 100) {
            for (RobotInfo enemy : rc.senseNearbyRobots(8, rc.getTeam().opponent())) {
                MapLocation loc = enemy.getLocation();
                if (rc.canSenseLocation(loc) && rc.senseMapInfo(loc).hasRuin()) {
                    moveToTarget(rc, loc);

                    while (rc.canSenseLocation(loc) && rc.senseRobotAtLocation(loc) != null && rc.senseRobotAtLocation(loc).getTeam().equals(rc.getTeam().opponent()) && rc.canAttack(loc)) {
                        rc.attack(loc);
                    }
                }
            }
        }

        MapLocation bestLoc = null;
        short bestScore = -9999;

        MapInfo[] infos = rc.senseNearbyMapInfos();

        for (MapInfo info : infos) {
            if (rc.canAttack(info.getMapLocation()) && !info.isWall() && !info.hasRuin()) {
                short score = attackProb(rc, info, infos);
                if (score > bestScore) {
                    bestScore = score;
                    bestLoc = info.getMapLocation();
                }
            }
        }

        if (bestScore > -30) {
            if(bestLoc != null && rc.canAttack(bestLoc)) {
                rc.attack(bestLoc);
            }
        }

        if (!moved) {
            //weightedExplore(rc);
//            MapLocation loc = Exploration.findNearestFrontier(rc);
//            if (loc != null) {
//                rc.setIndicatorString(loc.toString());
//            }
//            if (loc != null) {
//                //Exploration.moveToLocation(rc, loc);
//                bug2(rc, loc);
//            } else {
//                weightedExplore(rc);
//            }
//            Exploration.updateVisited(rc);
            weightedExplore(rc);
        }
    }

    private static short attackProb(RobotController rc, MapInfo tile, MapInfo[] infos) throws GameActionException {
        short probability = 0;
        MapLocation centerLoc = tile.getMapLocation();
        for (MapInfo inf : infos) {
            MapLocation loc = inf.getMapLocation();

            if (!loc.isWithinDistanceSquared(centerLoc, 2)) continue;

            if (inf.hasRuin() && rc.senseRobotAtLocation(loc) != null && rc.senseRobotAtLocation(loc).getTeam().equals(rc.getTeam().opponent())) {
                probability += 10;
            } else if (inf.hasRuin() && rc.senseRobotAtLocation(loc) != null && rc.senseRobotAtLocation(loc).getTeam().equals(rc.getTeam())) {
                probability -= 50;
            } else if (inf.hasRuin()) {
                probability -= 100;
            }

            PaintType paint = inf.getPaint();

            if (paint.isAlly()) {
                probability -= 10;
            } else {
                probability += 5;
            }
        }

        probability -= (short) ((300 - rc.getPaint()) >> 4 );

        return probability;
    }

    private static void withdrawPaintMicro(RobotController rc, int amount) throws GameActionException {
        if(detectedTowers[0] == null) {
            return;
        }
        Object[] result = getNearestTower(rc);
        MapLocation nearestTower = (MapLocation) result[0];
        rc.setIndicatorString(nearestTower.x + " " + nearestTower.y + " Started Going");
        while(!rc.canSenseLocation(nearestTower)) {
            bug2(rc, nearestTower);
        }
        while(rc.canSenseLocation(nearestTower) && !rc.canTransferPaint(nearestTower, Math.max(-rc.senseRobotAtLocation(nearestTower).getPaintAmount(), -amount))) {
            bug2(rc, nearestTower);
        }
        rc.setIndicatorString(nearestTower.x + " " + nearestTower.y + " Finished Going");
        if(rc.canSenseLocation(nearestTower) && (rc.senseRobotAtLocation(nearestTower) != null && rc.senseRobotAtLocation(nearestTower).getTeam().equals(rc.getTeam()))) {
            rc.transferPaint(nearestTower, Math.max(-rc.senseRobotAtLocation(nearestTower).getPaintAmount(), -amount));
            rc.setIndicatorString(nearestTower.x + " " + nearestTower.y + " Transferred");
        } else if(rc.canSenseLocation(nearestTower) && rc.senseRobotAtLocation(nearestTower) == null) {
            int o = (int) result[1];
            System.arraycopy(detectedTowers, o + 1, detectedTowers, o, 143 - o);
            withdrawPaintMicro(rc, amount);
        }
    }

    public static Object[] getNearestTower(RobotController rc) {
        MapLocation returner = detectedTowers[0];
        int dist = Integer.MAX_VALUE;
        int k = 0;
        for(int i = 1; i < head; i++) {
            int currDist = returner.distanceSquaredTo(detectedTowers[i]);
            if(currDist < dist) {
                returner = detectedTowers[i];
                dist = currDist;
                k = i;
            }
        }
        return new Object[]{returner, k};
    }

    public static void senseTowers(RobotController rc) throws GameActionException {
        for(MapLocation loc : rc.senseNearbyRuins(-1)) {
            if(rc.senseRobotAtLocation(loc) != null && rc.senseRobotAtLocation(loc).getTeam().equals(rc.getTeam()) && (rc.senseRobotAtLocation(loc).getType() == UnitType.LEVEL_ONE_PAINT_TOWER || rc.senseRobotAtLocation(loc).getType() == UnitType.LEVEL_TWO_PAINT_TOWER || rc.senseRobotAtLocation(loc).getType() == UnitType.LEVEL_THREE_PAINT_TOWER)) {
                boolean isOk = true;
                for(int i = 0; i < head; i++) {
                    if(detectedTowers[i].equals(loc)){
                        isOk = false;
                        break;
                    }
                }
                if(isOk) {
                    detectedTowers[head] = loc;
                    head++;
                }
            } else {
                int o = -1;
                for(int i = 0; i < head; i++) {
                    if(detectedTowers[i].equals(loc)){
                        o = i;
                        break;
                    }
                }
                if(o > -1) {
                    System.arraycopy(detectedTowers, o + 1, detectedTowers, o, 143 - o);
                    head--;
                }
            }
        }
    }

    private static void attackAndMoveTowards(RobotController rc, MapLocation target) throws GameActionException {
        if (rc.canAttack(target)) {
            rc.attack(target);
        } else {
            Direction dir = PathFind.bugNavigate(rc.getLocation(), target, rc);
            if (dir != null && rc.canMove(dir)) {
                rc.move(dir);
                lastVisited = dir;
            }
        }
    }

    private static void weightedExplore(RobotController rc) throws GameActionException {
        short[] probabilities = new short[directions.length];
        MapLocation currentLocation = rc.getLocation();

        for (MapInfo tile : rc.senseNearbyMapInfos()) {
            MapLocation loc = tile.getMapLocation();
            Direction dir = currentLocation.directionTo(loc);
            int dirIndex = Utils.getDirectionIndex(dir);
            if (dirIndex < 0) continue;

            PaintType paint = tile.getPaint();
            if (paint == PaintType.ENEMY_PRIMARY || paint == PaintType.ENEMY_SECONDARY) {
                probabilities[dirIndex] += 20; // Higher weight for enemy locations
            } else if (paint.isAlly()) {
                probabilities[dirIndex] -= 10; // Avoid allied areas
            }

            if (rc.canMove(dir)) {
                probabilities[dirIndex] += 30; // Encourage open and accessible areas
            }

            if (tile.isWall()) {
                probabilities[dirIndex] -= 50; // Discourage walls
            }

            if (dir == lastVisited) {
                probabilities[dirIndex] += 5; // Slight preference for continuity
            }
        }

        int bestDirIndex = 0;
        for (int i = 1; i < probabilities.length; i++) {
            if (probabilities[i] > probabilities[bestDirIndex]) {
                bestDirIndex = i;
            }
        }

        Direction moveDirection = directions[bestDirIndex];
        if (rc.canMove(moveDirection)) {
            rc.move(moveDirection);
            lastVisited = moveDirection;
        }
    }

    private static void attack(RobotController rc, boolean withinRange) throws GameActionException {
        if (withinRange) {
            MapLocation target = attackLoc[targetIndex];
            if (rc.canAttack(target)) {
                rc.attack(target);
            } else {
                moveToTarget(rc, target);
            }

            if (!rc.canSenseLocation(target) || rc.senseRobotAtLocation(target) == null) {
                targetIndex++;
                if (targetIndex >= attackLoc.length) {
                    onMission = false;
                }
            }
        } else {
            moveToTarget(rc, attackLoc[targetIndex]);
        }
    }

    private static void moveToTarget(RobotController rc, MapLocation target) throws GameActionException {
        /*Direction dir = PathFind.bugNavigate(rc.getLocation(), target, rc);
        if (dir != null && rc.canMove(dir)) {
            rc.move(dir);
        }*/
        PathFind.bug2(rc, target);
    }

    private static boolean isWithinRange(RobotController rc) throws GameActionException {
        for (MapInfo info : rc.senseNearbyMapInfos()) {
            if (info.getMapLocation().equals(attackLoc[targetIndex])) {
                return true;
            }
        }
        return false;
    }
}
