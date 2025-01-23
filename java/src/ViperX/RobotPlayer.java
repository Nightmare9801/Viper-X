package ViperX;

public class RobotPlayer {

    // Main run method - entry point for the bot
    public static void run(RobotController rc) throws GameActionException {
        switch (rc.getType()) {
            case HQ:
                runHQ(rc);
                break;
            case PAINTER:
                runPainter(rc);
                break;
            case SOLDIER:
                runSoldier(rc);
                break;
            // Add other unit types if applicable
        }
    }

    /**
     * HQ Logic: Spawns units and directs the team.
     */
    private static void runHQ(RobotController rc) throws GameActionException {
        while (true) {
            try {
                // Spawn painters aggressively
                if (rc.isBuildReady() && rc.getTeamResources() > RobotType.PAINTER.cost) {
                    for (Direction dir : Direction.allDirections()) {
                        if (rc.canBuildRobot(RobotType.PAINTER, dir)) {
                            rc.buildRobot(RobotType.PAINTER, dir);
                            break;
                        }
                    }
                }

                // Spawn soldiers periodically for defense/offense
                if (rc.isBuildReady() && rc.getTeamResources() > RobotType.SOLDIER.cost + 10) {
                    for (Direction dir : Direction.allDirections()) {
                        if (rc.canBuildRobot(RobotType.SOLDIER, dir)) {
                            rc.buildRobot(RobotType.SOLDIER, dir);
                            break;
                        }
                    }
                }

                Clock.yield();
            } catch (Exception e) {
                System.out.println("HQ Exception: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    /**
     * Painter Logic: Paints aggressively and explores the map.
     */
    private static void runPainter(RobotController rc) throws GameActionException {
        while (true) {
            try {
                // Paint current location if possible
                if (rc.canInteractWithTile(rc.getLocation())) {
                    rc.paint(rc.getLocation());
                }

                // Move towards unpainted tiles
                MapLocation target = findNearestUnpaintedTile(rc);
                if (target != null) {
                    moveTo(rc, target);
                }

                Clock.yield();
            } catch (Exception e) {
                System.out.println("Painter Exception: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    /**
     * Soldier Logic: Defends allies and engages enemies.
     */
    private static void runSoldier(RobotController rc) throws GameActionException {
        while (true) {
            try {
                // Attack nearby enemies
                RobotInfo[] enemies = rc.senseNearbyRobots(rc.getType().sensorRadiusSquared, rc.getTeam().opponent());
                if (enemies.length > 0) {
                    if (rc.canAttack(enemies[0].location)) {
                        rc.attack(enemies[0].location);
                    }
                }

                // Move towards allied painters or unguarded zones
                MapLocation target = findNearestAllyPainterOrUnguardedZone(rc);
                if (target != null) {
                    moveTo(rc, target);
                }

                Clock.yield();
            } catch (Exception e) {
                System.out.println("Soldier Exception: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    /**
     * Utility: Finds the nearest unpainted tile.
     */
    private static MapLocation findNearestUnpaintedTile(RobotController rc) throws GameActionException {
        for (Direction dir : Direction.allDirections()) {
            MapLocation loc = rc.getLocation().add(dir);
            if (rc.canSenseLocation(loc) && !rc.isTilePainted(loc)) {
                return loc;
            }
        }
        return null;
    }

    /**
     * Utility: Finds the nearest ally painter or unguarded zone.
     */
    private static MapLocation findNearestAllyPainterOrUnguardedZone(RobotController rc) throws GameActionException {
        RobotInfo[] allies = rc.senseNearbyRobots(rc.getType().sensorRadiusSquared, rc.getTeam());
        for (RobotInfo ally : allies) {
            if (ally.getType() == RobotType.PAINTER) {
                return ally.location;
            }
        }
        return null; // Default to HQ or other logic if no target
    }

    /**
     * Utility: Moves towards a target location.
     */
    private static void moveTo(RobotController rc, MapLocation target) throws GameActionException {
        if (rc.isMoveReady()) {
            Direction dir = rc.getLocation().directionTo(target);
            if (rc.canMove(dir)) {
                rc.move(dir);
            }
        }
    }
}

