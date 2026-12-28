package com.gdxstudio.runtime;

import com.badlogic.gdx.scenes.scene2d.Action;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;

/** Convierte las animaciones declaradas en Actions de Scene2D (E1). */
public final class AnimationApplier {
    public static Action toAction(UiAnimation animation) {
        Action action;
        switch (animation.type) {
            case "fadeIn":
                action = Actions.fadeIn((float) animation.duration);
                break;
            case "fadeOut":
                action = Actions.fadeOut((float) animation.duration);
                break;
            case "moveBy":
                action = Actions.moveBy(num(animation, "dx"), num(animation, "dy"), (float) animation.duration);
                break;
            case "moveTo":
                action = Actions.moveTo(num(animation, "x"), num(animation, "y"), (float) animation.duration);
                break;
            case "scaleTo":
                action = Actions.scaleTo(num(animation, "scaleX"), num(animation, "scaleY"),
                        (float) animation.duration);
                break;
            case "rotateTo":
                action = Actions.rotateTo(num(animation, "rotation"), (float) animation.duration);
                break;
            default:
                throw new UiException("Animación desconocida: '" + animation.type + "'");
        }
        return animation.delay > 0 ? Actions.delay((float) animation.delay, action) : action;
    }

    public static void apply(UiNode node, java.util.Map<String, Actor> byId) {
        if (node.animations != null) {
            Actor actor = byId.get(node.id);
            if (actor != null)
                for (UiAnimation animation : node.animations) actor.addAction(toAction(animation));
        }
        if (node.rows != null)
            for (java.util.List<UiNode> row : node.rows)
                for (UiNode child : row) apply(child, byId);
        if (node.children != null)
            for (UiNode child : node.children) apply(child, byId);
    }

    private static float num(UiAnimation animation, String key) {
        Object value = animation.params.get(key);
        return value instanceof Number ? ((Number) value).floatValue() : 0f;
    }

    private AnimationApplier() {}
}
