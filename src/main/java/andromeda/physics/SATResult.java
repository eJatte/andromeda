package andromeda.physics;

import org.joml.Vector3f;

public record SATResult(boolean colliding, Vector3f normal, float depth) {
}
