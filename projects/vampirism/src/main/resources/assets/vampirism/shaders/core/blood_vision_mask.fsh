#version 330

uniform sampler2D Sampler0;

in vec4 vertexColor;
in vec2 texCoord0;

out vec4 fragColor;

// flat silhouette of a blood vision entity. The texture is only used to cut out transparent parts of the model,
// the vertex color is premultiplied by the caller (rgb = color * strength, a = strength)
void main() {
    if (texture(Sampler0, texCoord0).a == 0.0) {
        discard;
    }
    fragColor = vertexColor;
}
