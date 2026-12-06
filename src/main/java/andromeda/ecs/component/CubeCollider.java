package andromeda.ecs.component;

import org.joml.Vector3f;

public class CubeCollider implements Component {

    public Vector3f size = new Vector3f(1, 1, 1);
    public boolean debug = false;

    @Override
    public ComponentType componentType() {
        return ComponentType.CUBE_COLLIDER;
    }

    @Override
    public Component createComponent() {
        return new CubeCollider();
    }

    @Override
    public Component copy() {
        CubeCollider copy = new CubeCollider();
        copy.size = new Vector3f(this.size);
        copy.debug = this.debug;
        return copy;
    }
}
