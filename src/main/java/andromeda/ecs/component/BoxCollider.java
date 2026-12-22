package andromeda.ecs.component;

import org.joml.Vector3f;

public class BoxCollider implements Component {

    public Vector3f size = new Vector3f(1, 1, 1);
    public boolean debug = false;

    @Override
    public ComponentType componentType() {
        return ComponentType.BOX_COLLIDER;
    }

    @Override
    public Component createComponent() {
        return new BoxCollider();
    }

    @Override
    public Component copy() {
        BoxCollider copy = new BoxCollider();
        copy.size = new Vector3f(this.size);
        copy.debug = this.debug;
        return copy;
    }
}
