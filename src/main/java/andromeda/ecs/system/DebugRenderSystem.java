package andromeda.ecs.system;

import andromeda.config.DebugSettings;
import andromeda.ecs.Ecs;
import andromeda.ecs.component.CubeCollider;
import andromeda.ecs.component.RigidBody;
import andromeda.ecs.component.SphereCollider;
import andromeda.framebuffer.GBuffer;
import andromeda.geometry.Geometry;
import andromeda.geometry.Primitives;
import andromeda.projection.Camera;
import andromeda.shader.Program;
import andromeda.util.Colors;
import andromeda.util.GraphicsMath;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Set;

import static andromeda.ecs.component.ComponentType.*;
import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL13C.GL_TEXTURE0;
import static org.lwjgl.opengl.GL30C.GL_FRAMEBUFFER;
import static org.lwjgl.opengl.GL30C.glBindFramebuffer;

public class DebugRenderSystem extends EcsSystem {
    static interface DebugDraw {
        void draw(Camera camera, GBuffer gBuffer, Program program);
    }

    static class DebugDrawVector implements DebugDraw {
        private Vector3f dir, origin, color = Colors.Debug.GREEN;
        float scale = 1;

        public DebugDrawVector(Vector3f dir, Vector3f origin) {
            this.dir = dir;
            this.origin = origin;
        }

        public DebugDrawVector(Vector3f dir, Vector3f origin, Vector3f color) {
            this.dir = dir;
            this.origin = origin;
            this.color = color;
        }

        public DebugDrawVector(Vector3f dir, Vector3f origin, Vector3f color, float scale) {
            this.dir = dir;
            this.origin = origin;
            this.color = color;
            this.scale = scale;
        }

        public void draw(Camera camera, GBuffer gBuffer, Program program) {
            DebugRenderSystem.debugDrawVector(camera, gBuffer, program, dir, origin, scale, color);
        }

    }


    private Program debugProgram;
    private CameraSystem cameraSystem;
    private TransformSystem transformSystem;
    private RenderSystem renderSystem;
    private Queue<DebugDraw> debugDrawQueue;

    public DebugRenderSystem(Ecs ecs) {
        super(ecs);
    }

    @Override
    public void init() {
        this.debugProgram = Program.loadShader("shaders/debug_lineloop.vert", "shaders/debug_lineloop.frag");
        this.cameraSystem = ecs.getSystem(CameraSystem.class);
        this.transformSystem = ecs.getSystem(TransformSystem.class);
        this.renderSystem = ecs.getSystem(RenderSystem.class);
        this.debugDrawQueue = new LinkedList<>();
    }

    @Override
    public Set<Signature> getSignatures() {
        return Set.of(Signature.of(TRANSFORM, SPHERE_COLLIDER), Signature.of(TRANSFORM, CUBE_COLLIDER), Signature.of(TRANSFORM, RIGID_BODY));
    }

    @Override
    public void update() {
        Camera camera = cameraSystem.getCurrentMainCamera();
        GBuffer gBuffer = renderSystem.getGBuffer();

        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        glClear(GL_DEPTH_BUFFER_BIT);
        glEnable(GL_DEPTH_TEST);

        var sphereColliderEntities = this.getEntities(TRANSFORM, SPHERE_COLLIDER);
        for (int entityId : sphereColliderEntities) {
            debugDrawSphereCollider(entityId, camera, gBuffer);
        }

        var cubeColliderEntities = this.getEntities(TRANSFORM, CUBE_COLLIDER);
        for (int entityId : cubeColliderEntities) {
            debugDrawCubeCollider(entityId, camera, gBuffer);
        }

        var rigidBodyEntities = this.getEntities(TRANSFORM, RIGID_BODY);
        for (int entityId : rigidBodyEntities) {
            debugDrawRigidBody(entityId, camera, gBuffer);
        }

        while (!debugDrawQueue.isEmpty()) {
            debugDrawQueue.remove().draw(camera, gBuffer, this.debugProgram);
        }
    }

    public void drawVector(Vector3f dir, Vector3f origin, Vector3f color, float scale) {
        debugDrawQueue.add(new DebugDrawVector(dir, origin, color, scale));
    }

    public void drawVector(Vector3f dir, Vector3f origin, Vector3f color) {
        debugDrawQueue.add(new DebugDrawVector(dir, origin, color));
    }

    public void drawVector(Vector3f dir, Vector3f origin) {
        debugDrawQueue.add(new DebugDrawVector(dir, origin));
    }

    private void debugDrawSphereCollider(int entityId, Camera camera, GBuffer gBuffer) {
        SphereCollider sphereCollider = ecs.getComponent(SphereCollider.class, entityId);
        if (sphereCollider.debug || DebugSettings.Colliders.enabled) {
            debugDrawSphere(camera, transformSystem.getGlobalPosition(entityId), sphereCollider.radius, gBuffer, Colors.Debug.GREEN);
        }
    }

    private void debugDrawCubeCollider(int entityId, Camera camera, GBuffer gBuffer) {
        CubeCollider cubeCollider = ecs.getComponent(CubeCollider.class, entityId);
        if (cubeCollider.debug || DebugSettings.Colliders.enabled) {
            debugDrawCube(camera, transformSystem.getGlobalTransform(entityId), cubeCollider.size, gBuffer, Colors.Debug.GREEN);
        }
    }

    private void debugDrawRigidBody(int entityId, Camera camera, GBuffer gBuffer) {
        RigidBody rigidBody = ecs.getComponent(RigidBody.class, entityId);
        if (DebugSettings.Physics.rigid_bodies) {
            debugDrawVector(camera, gBuffer, this.debugProgram, rigidBody.velocity, transformSystem.getGlobalPosition(entityId), 1, Colors.Debug.BLUE);
        }
    }

    private void debugDrawSphere(Camera camera, Vector3f position, float radius, GBuffer gBuffer, Vector3f color) {
        Matrix4f zAxis = new Matrix4f().translate(position);
        Matrix4f yAxis = zAxis.rotate(GraphicsMath.DEG2RAD * 90, new Vector3f(1, 0, 0), new Matrix4f());
        Matrix4f xAxis = zAxis.rotate(GraphicsMath.DEG2RAD * 90, new Vector3f(0, 1, 0), new Matrix4f());
        this.debugProgram.use();
        this.debugProgram.setCamera(camera);
        this.debugProgram.setVec3("color", color);
        this.debugProgram.setFloat("radius", radius);

        this.debugProgram.setInt("g_position", 0);
        gBuffer.bindTexture("position", GL_TEXTURE0);

        this.debugProgram.setBool("screen_space", true);
        this.debugProgram.setMat4("model", zAxis);
        Primitives.circle().drawLineLoop();

        this.debugProgram.setBool("screen_space", false);

        this.debugProgram.setMat4("model", zAxis);
        Primitives.circle().drawLineLoop();
        this.debugProgram.setMat4("model", yAxis);
        Primitives.circle().drawLineLoop();
        this.debugProgram.setMat4("model", xAxis);
        Primitives.circle().drawLineLoop();
    }

    private void debugDrawCube(Camera camera, Matrix4f model, Vector3f width, GBuffer gBuffer, Vector3f color) {
        Matrix4f widthMatrix = new Matrix4f().scale(width);

        this.debugProgram.use();
        this.debugProgram.setCamera(camera);
        this.debugProgram.setVec3("color", color);
        this.debugProgram.setFloat("radius", 1);

        this.debugProgram.setInt("g_position", 0);
        gBuffer.bindTexture("position", GL_TEXTURE0);

        this.debugProgram.setBool("screen_space", false);

        this.debugProgram.setMat4("model", model.mul(widthMatrix, new Matrix4f()));
        Primitives.lineLoopCube().drawLineLoop();
    }

    private static void debugDrawVector(Camera camera, GBuffer gBuffer, Program program, Vector3f v, Vector3f origin, float scaleFactor, Vector3f color) {
        if (v.lengthSquared() < 1e-8f) {
            return;
        }

        program.use();
        program.setCamera(camera);
        program.setVec3("color", color);
        program.setFloat("radius", 1);

        program.setInt("g_position", 0);
        gBuffer.bindTexture("position", GL_TEXTURE0);

        program.setBool("screen_space", false);

        Vector3f dir = v.normalize(new Vector3f());
        float length = v.length() * scaleFactor;
        float cone_height = Math.min(0.1f, length / 4);

        Vector3f up = (Math.abs(dir.y) > 0.999f) ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);

        Matrix4f model = new Matrix4f()
                .translate(origin)
                .rotateTowards(dir, up)
                // using line loop with width produced a slight protrusion at the end of the line,
                // so we scale down by half the height of the cone to hide it
                .scale(length - cone_height / 2);

        program.setVec3("color", color);
        program.setMat4("model", model);
        Primitives.line().drawLineLoop();

        model = new Matrix4f()
                .translate(origin)
                .translate(dir.mul(length - cone_height))
                .rotateTowards(dir, up)
                .rotate(GraphicsMath.DEG2RAD * 90, new Vector3f(1, 0, 0))
                .scale(cone_height);

        program.setVec3("color", color);
        program.setMat4("model", model);
        Primitives.cone().draw();
    }


    @Override
    public SystemType type() {
        return SystemType.DEBUG_RENDER;
    }
}
