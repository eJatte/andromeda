package andromeda.physics;

import andromeda.ecs.Ecs;
import andromeda.ecs.component.CubeCollider;
import andromeda.ecs.component.SphereCollider;
import andromeda.ecs.component.Transform;
import andromeda.ecs.event.CollisionEvent;
import andromeda.ecs.system.DebugRenderSystem;
import andromeda.util.Colors;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class CollisionDetection {

    public static List<Collision> resolveCollisions(Set<Integer> sphereColliderEntities, Set<Integer> cubeColliderEntities, Ecs ecs) {
        List<Collision> collisions = new ArrayList<>();

        collisions.addAll(resolveSphereColliderCollision(sphereColliderEntities, ecs));

        collisions.addAll(resolveCubeColliderCollision(cubeColliderEntities, ecs));

        return collisions;
    }

    private static List<Collision> resolveSphereColliderCollision(Set<Integer> sphereColliderEntities, Ecs ecs) {
        List<Collision> collisions = new ArrayList<>();
        Integer[] e = sphereColliderEntities.toArray(Integer[]::new);

        for (int i = 0; i < e.length; i++) {
            int e1 = e[i];
            SphereCollider c1 = ecs.getComponent(SphereCollider.class, e1);
            Transform t1 = ecs.getComponent(Transform.class, e1);
            for (int j = i + 1; j < e.length; j++) {
                int e2 = e[j];
                SphereCollider c2 = ecs.getComponent(SphereCollider.class, e2);
                Transform t2 = ecs.getComponent(Transform.class, e2);
                var collison = resolveCollisionSphereSphere(c1, t1, c2, t2, e1, e2);
                collison.ifPresent(collisions::add);
            }
            float diff = -t1.getPosition().y;
            float distance = Math.abs(diff);
            float depth = distance - c1.radius;

            // Hardcoded collision with ground at y=0
            if(depth <= 0) {
                Vector3f normal = new Vector3f(0, diff < 0 ? -1 : 1, 0);
                Vector3f contactPoint = new Vector3f(t1.getPosition().x, 0, t1.getPosition().z);
                collisions.add(new Collision(normal, Math.abs(depth), contactPoint, e1, -1));
            }
        }

        return collisions;
    }

    private static List<Collision> resolveCubeColliderCollision(Set<Integer> cubeColliderEntities, Ecs ecs) {
        List<Collision> collisions = new ArrayList<>();
        Integer[] e = cubeColliderEntities.toArray(Integer[]::new);

        for (int i = 0; i < e.length; i++) {
            int e1 = e[i];
            CubeCollider c1 = ecs.getComponent(CubeCollider.class, e1);
            Transform t1 = ecs.getComponent(Transform.class, e1);
            for (int j = i + 1; j < e.length; j++) {
                int e2 = e[j];
                CubeCollider c2 = ecs.getComponent(CubeCollider.class, e2);
                Transform t2 = ecs.getComponent(Transform.class, e2);
                var collison = resolveCollisionCubeCube(c1, t1, c2, t2, e1, e2);
                collison.ifPresent(collisions::add);
            }

            var normals = getFaceNormals(t1);

            ecs.getSystem(DebugRenderSystem.class).drawVector(normals.get(0), t1.getPosition(), Colors.Debug.RED);
            ecs.getSystem(DebugRenderSystem.class).drawVector(normals.get(1), t1.getPosition(), Colors.Debug.GREEN);
            ecs.getSystem(DebugRenderSystem.class).drawVector(normals.get(2), t1.getPosition(), Colors.Debug.BLUE);




            // TODO Hardcoded collision with ground at y=0

        }

        return collisions;
    }

    private static Optional<Collision> resolveCollisionSphereSphere(SphereCollider c_a, Transform t_a, SphereCollider c_b, Transform t_b, int e_a, int e_b) {
        Vector3f diff = t_b.getPosition().sub(t_a.getPosition(), new Vector3f());

        float distance = diff.length();
        float depth = distance - (c_a.radius + c_b.radius);

        if (depth <= 0) {
            float distanceToContact = c_a.radius - depth * 0.5f;
            Vector3f normal = diff.normalize();
            Vector3f contactPoint = normal.mul(distanceToContact, new Vector3f()).add(t_a.getPosition());
            return Optional.of(new Collision(normal, Math.abs(depth), contactPoint, e_a, e_b));
        }
        else {
            return Optional.empty();
        }
    }

    private static Optional<Collision> resolveCollisionCubeCube(CubeCollider c_a, Transform t_a, CubeCollider c_b, Transform t_b, int e_a, int e_b) {
        // TODO Add bias for edge-edge collisions due to floating point errors.

        var face_normals_a = getFaceNormals(t_a);
        var face_normals_b = getFaceNormals(t_b);

        return Optional.empty();
    }

    private static List<Vector3f> getFaceNormals(Transform t) {
        List<Vector4f> baseNormals = new ArrayList<>();
        baseNormals.add(new Vector4f(1, 0, 0, 0));
        baseNormals.add(new Vector4f(0, 1, 0, 0));
        baseNormals.add(new Vector4f(0, 0, 1, 0));

        return baseNormals.stream().map(n -> n.mul(t.getLocalTransform()).xyz(new Vector3f())).toList();
    }
}
