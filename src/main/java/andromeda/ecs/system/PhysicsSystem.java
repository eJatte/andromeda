package andromeda.ecs.system;

import andromeda.ecs.Ecs;
import andromeda.ecs.component.*;
import andromeda.physics.collision.Collision;
import andromeda.physics.collision.CollisionDetection;
import andromeda.physics.Integration;
import andromeda.physics.Solver;

import java.util.List;
import java.util.Set;

public class PhysicsSystem extends EcsSystem {
    public PhysicsSystem(Ecs ecs) {
        super(ecs);
    }

    @Override
    public Set<Signature> getSignatures() {
        return Set.of(Signature.of(ComponentType.TRANSFORM, ComponentType.RIGID_BODY), Signature.of(ComponentType.TRANSFORM, ComponentType.SPHERE_COLLIDER), Signature.of(ComponentType.TRANSFORM, ComponentType.BOX_COLLIDER));
    }

    @Override
    public void update() {
        var rigidBodyEntities = this.getEntities(Signature.of(ComponentType.TRANSFORM, ComponentType.RIGID_BODY));
        Integration.integrate(rigidBodyEntities, ecs);

        var sphereColliderEntities = this.getEntities(Signature.of(ComponentType.TRANSFORM, ComponentType.SPHERE_COLLIDER));

        var cubeColliderEntities = this.getEntities(Signature.of(ComponentType.TRANSFORM, ComponentType.BOX_COLLIDER));

        List<Collision> collisions = CollisionDetection.resolveCollisions(sphereColliderEntities, cubeColliderEntities, ecs);

        Solver.solve(collisions, ecs);
    }



    @Override
    public SystemType type() {
        return SystemType.PHYSICS;
    }
}
