package ViperX;

import battlecode.common.*;
import java.util.Random;

public class Splasher {

    static MapLocation currTarget = null;
    static boolean onMission = false;
    static MapLocation[] attackLoc = new MapLocation[3];
    static boolean[] visitedLoc = new boolean[3];
    static int targetIndex = 0;
    static int attackCount = 0;

    static boolean[][] visited = null;
    static final Random rng = new Random(6147);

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
        }

        if (!onMission) {
            processMessages(rc);
        }

        if (onMission) {
            executeMission(rc);
        } else {
            exploreAndAttack(rc);
        }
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
        onMission = attackCount > 0;
    }

    private static void executeMission(RobotController rc) throws GameActionException {
        boolean withinRange = isWithinRange(rc);
        attack(rc, withinRange);
    }

    private static void exploreAndAttack(RobotController rc) throws GameActionException {
        boolean moved = false;

        for (RobotInfo enemy : rc.senseNearbyRobots()) {
            if (enemy.getTeam().equals(rc.getTeam().opponent())) {
                currTarget = enemy.getLocation();
                attackAndMoveTowards(rc, currTarget);
                moved = true;
                break;
            }
        }

        if (!moved) {
            weightedExplore(rc);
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
            if (paint.isEnemy()) {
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
        Direction dir = PathFind.bugNavigate(rc.getLocation(), target, rc);
        if (dir != null && rc.canMove(dir)) {
            rc.move(dir);
        }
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
