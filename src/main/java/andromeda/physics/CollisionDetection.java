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
                var collison = resolveCollisionCubeCube(c1, t1, c2, t2, e1, e2, ecs);
                collison.ifPresent(collisions::add);
            }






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

    private static Optional<Collision> resolveCollisionCubeCube(CubeCollider c_a, Transform t_a, CubeCollider c_b, Transform t_b, int e_a, int e_b, Ecs ecs) {
        // TODO Add  in depth test (overlap) for edge-edge collisions due to floating point errors.

        var face_normals_a = getFaceNormals(t_a);

        for (var n : face_normals_a) {
            System.out.println(n.x + "," + n.y + "," + n.z);
        }

        var face_normals_b = getFaceNormals(t_b);
        var edge_normals = calculateEdgeNormals(face_normals_a, face_normals_b);

        debugDrawFaceNormals(face_normals_a, t_a, ecs);
        debugDrawFaceNormals(face_normals_b, t_b, ecs);
        debugDrawFaceNormals(face_normals_a, t_a, ecs);

        debugDrawEdgeNormals(edge_normals, t_a, ecs);

        var corners_a = calculateCubeColliderCorners(c_a, t_a);
        var corners_b = calculateCubeColliderCorners(c_b, t_b);


        for (var normal : corners_a) {
            ecs.getSystem(DebugRenderSystem.class).drawVector(new Vector3f(0.1f), normal, Colors.Debug.MAGENTA);
        }

        for (var normal : corners_b) {
            ecs.getSystem(DebugRenderSystem.class).drawVector(new Vector3f(0.1f), normal, Colors.Debug.MAGENTA);
        }

        return Optional.empty();
    }

    private static void debugDrawEdgeNormals(List<Vector3f> normals, Transform t, Ecs ecs) {
        for (var normal : normals) {
            ecs.getSystem(DebugRenderSystem.class).drawVector(normal, t.getPosition(), Colors.Debug.MAGENTA);
        }
    }

    private static void debugDrawFaceNormals(List<Vector3f> normals, Transform t, Ecs ecs) {
        ecs.getSystem(DebugRenderSystem.class).drawVector(normals.get(0), t.getPosition(), Colors.Debug.RED);
        ecs.getSystem(DebugRenderSystem.class).drawVector(normals.get(1), t.getPosition(), Colors.Debug.GREEN);
        ecs.getSystem(DebugRenderSystem.class).drawVector(normals.get(2), t.getPosition(), Colors.Debug.BLUE);
    }

    private static List<Vector3f> getFaceNormals(Transform t) {
        List<Vector4f> baseNormals = new ArrayList<>();
        baseNormals.add(new Vector4f(1, 0, 0, 0));
        baseNormals.add(new Vector4f(0, 1, 0, 0));
        baseNormals.add(new Vector4f(0, 0, 1, 0));

        return baseNormals.stream().map(n -> n.mul(t.getLocalTransform()).normalize().xyz(new Vector3f())).toList();
    }

    private static List<Vector3f> calculateEdgeNormals(List<Vector3f> edges_a, List<Vector3f> edges_b) {
        List<Vector3f> edgeNormals = new ArrayList<>();
        for(var edge_a : edges_a) {
            for (var edge_b : edges_b) {
                Vector3f edgeNormal = edge_a.cross(edge_b, new Vector3f());
                edgeNormals.add(edgeNormal.normalize());
            }
        }

        return edgeNormals;
    }

    private static List<Vector3f> calculateCubeColliderCorners(CubeCollider c, Transform t) {
        float x = 0.5f * c.size.x;
        float y = 0.5f * c.size.y;
        float z = 0.5f * c.size.z;

        List<Vector4f> corners = List.of(
                new Vector4f(x, y, z, 1),
                new Vector4f(-x, y, z, 1),
                new Vector4f(-x, y, -z, 1),
                new Vector4f(x, y, -z, 1),

                new Vector4f(x, -y, z, 1),
                new Vector4f(-x, -y, z, 1),
                new Vector4f(-x, -y, -z, 1),
                new Vector4f(x, -y, -z, 1)
        );

        return corners.stream().map(p -> p.mul(t.getLocalTransform()).xyz(new Vector3f())).toList();
    }
}
