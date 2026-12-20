/* The C twin of Lumen: the same path tracer as the Pasthon program beside it, in one file
   and one thread, to compare pictures and times with.

       gcc -O1 -std=c99 -ffp-contract=off -o lumen-c lumen.c -lm
       ./lumen-c scene.json -o out.png [--seed N] [--samples N] [--size WxH]

   It does every sum in the order in which the Pasthon units do it, with the same random
   numbers (xoshiro256** seeded through SplitMix64, as the unit Random), so the same seed
   gives the same pixels. The comment before each part names the unit that it follows.
   What it leaves out: the checks of a scene (it trusts the file), --jobs, --budget and
   --compare; and its PNG file isn't compressed. */

#define _POSIX_C_SOURCE 199309L

#include <math.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>

/* ---------------------------------------------------------------- Vectors.pst */

typedef struct { double x, y, z; } Vec3;

static Vec3 vec3(double x, double y, double z) { Vec3 v = {x, y, z}; return v; }
static Vec3 plus(Vec3 a, Vec3 b) { return vec3(a.x + b.x, a.y + b.y, a.z + b.z); }
static Vec3 minus(Vec3 a, Vec3 b) { return vec3(a.x - b.x, a.y - b.y, a.z - b.z); }
static Vec3 negate(Vec3 a) { return vec3(-a.x, -a.y, -a.z); }
static Vec3 scaled(Vec3 a, double s) { return vec3(a.x * s, a.y * s, a.z * s); }
static Vec3 tinted(Vec3 a, Vec3 b) { return vec3(a.x * b.x, a.y * b.y, a.z * b.z); }
static Vec3 divided(Vec3 a, double s) { return vec3(a.x / s, a.y / s, a.z / s); }
static double dot(Vec3 a, Vec3 b) { return a.x * b.x + a.y * b.y + a.z * b.z; }
static Vec3 cross(Vec3 a, Vec3 b) {
    return vec3(a.y * b.z - a.z * b.y, a.z * b.x - a.x * b.z, a.x * b.y - a.y * b.x);
}
static Vec3 normalize(Vec3 a) { return divided(a, sqrt(dot(a, a))); }
static double along(Vec3 a, int axis) { return axis == 0 ? a.x : axis == 1 ? a.y : a.z; }
static Vec3 axis_vector(int axis) { return vec3(axis == 0, axis == 1, axis == 2); }
static double least(double a, double b) { return b < a ? b : a; }
static double most(double a, double b) { return b > a ? b : a; }
static Vec3 lowest(Vec3 a, Vec3 b) { return vec3(least(a.x, b.x), least(a.y, b.y), least(a.z, b.z)); }
static Vec3 highest(Vec3 a, Vec3 b) { return vec3(most(a.x, b.x), most(a.y, b.y), most(a.z, b.z)); }

static const Vec3 ZERO = {0.0, 0.0, 0.0};
static const Vec3 WHITE = {1.0, 1.0, 1.0};

/* ------------------------------------------------------------ Random.pst (std) */

typedef struct { uint64_t s[4]; } Generator;

static uint64_t split_mix(uint64_t *state) {
    uint64_t z = (*state += 0x9E3779B97F4A7C15u);
    z = (z ^ (z >> 30)) * 0xBF58476D1CE4E5B9u;
    z = (z ^ (z >> 27)) * 0x94D049BB133111EBu;
    return z ^ (z >> 31);
}

static Generator generator(int64_t seed) {
    uint64_t state = (uint64_t)seed;
    Generator g;
    for (int k = 0; k < 4; k++) g.s[k] = split_mix(&state);
    return g;
}

static uint64_t rotate(uint64_t x, int k) { return (x << k) | (x >> (64 - k)); }

static uint64_t next_bits(Generator *g) {
    uint64_t result = rotate(g->s[1] * 5, 7) * 9;
    uint64_t t = g->s[1] << 17;
    g->s[2] ^= g->s[0];
    g->s[3] ^= g->s[1];
    g->s[1] ^= g->s[2];
    g->s[0] ^= g->s[3];
    g->s[2] ^= t;
    g->s[3] = rotate(g->s[3], 45);
    return result;
}

static double random_real(Generator *g) {
    return (double)(int64_t)(next_bits(g) >> 11) / 9007199254740992.0;
}

/* --------------------------------------------------------------- Geometry.pst */

#define FAR 1.0e30
#define NEAR 1.0e-6

typedef struct { Vec3 origin, direction; } Ray;
typedef struct { Vec3 low, high; } Bounds;
typedef struct { double enter, leave; } Span;

enum { BALL, FACET, BLOCK };

typedef struct {
    int kind;
    Vec3 center; double radius;             /* a ball */
    Vec3 corner, edge_b, edge_c, normal;    /* a facet */
    Vec3 low, high;                         /* a block */
} Solid;

static Vec3 ray_at(Ray ray, double distance) { return plus(ray.origin, scaled(ray.direction, distance)); }

static Vec3 inverse(Ray ray) {
    return vec3(1.0 / ray.direction.x, 1.0 / ray.direction.y, 1.0 / ray.direction.z);
}

static Bounds join(Bounds a, Bounds b) {
    Bounds joined = {lowest(a.low, b.low), highest(a.high, b.high)};
    return joined;
}

static Vec3 center_of(Bounds b) { return scaled(plus(b.low, b.high), 0.5); }

static int longest_axis(Bounds b) {
    Vec3 size = minus(b.high, b.low);
    if (size.x >= size.y && size.x >= size.z) return 0;
    return size.y >= size.z ? 1 : 2;
}

static Bounds bounds_of(const Solid *s) {
    Bounds around;
    if (s->kind == BALL) {
        Vec3 reach = vec3(s->radius, s->radius, s->radius);
        around.low = minus(s->center, reach);
        around.high = plus(s->center, reach);
    } else if (s->kind == FACET) {
        Vec3 b = plus(s->corner, s->edge_b);
        Vec3 c = plus(s->corner, s->edge_c);
        around.low = lowest(s->corner, lowest(b, c));
        around.high = highest(s->corner, highest(b, c));
    } else {
        around.low = s->low;
        around.high = s->high;
    }
    return around;
}

static Span span(Vec3 low, Vec3 high, Ray ray, Vec3 inv) {
    Span inside = {-FAR, FAR};
    for (int axis = 0; axis < 3; axis++) {
        double near = (along(low, axis) - along(ray.origin, axis)) * along(inv, axis);
        double far = (along(high, axis) - along(ray.origin, axis)) * along(inv, axis);
        inside.enter = most(inside.enter, least(near, far));
        inside.leave = least(inside.leave, most(near, far));
    }
    return inside;
}

static int meets(Bounds b, Ray ray, Vec3 inv, double at_least, double at_most) {
    Span inside = span(b.low, b.high, ray, inv);
    return inside.enter <= inside.leave && inside.leave > at_least && inside.enter < at_most;
}

/* Whether the ray meets the solid between the two distances; if so, *distance is where. */
static int distance_along(const Solid *s, Ray ray, double at_least, double at_most, double *distance) {
    if (s->kind == BALL) {
        Vec3 to_origin = minus(ray.origin, s->center);
        double half = dot(to_origin, ray.direction);
        double discriminant = half * half - (dot(to_origin, to_origin) - s->radius * s->radius);
        if (discriminant < 0.0) return 0;
        double root = sqrt(discriminant);
        double nearer = -half - root;
        if (nearer > at_least && nearer < at_most) { *distance = nearer; return 1; }
        double farther = -half + root;
        if (farther > at_least && farther < at_most) { *distance = farther; return 1; }
        return 0;
    }
    if (s->kind == FACET) {
        Vec3 p = cross(ray.direction, s->edge_c);
        double determinant = dot(s->edge_b, p);
        if (fabs(determinant) < 1.0e-12) return 0;
        Vec3 to_origin = minus(ray.origin, s->corner);
        double share_b = dot(to_origin, p) / determinant;
        if (share_b < 0.0 || share_b > 1.0) return 0;
        Vec3 q = cross(to_origin, s->edge_b);
        double share_c = dot(ray.direction, q) / determinant;
        if (share_c < 0.0 || share_b + share_c > 1.0) return 0;
        double d = dot(s->edge_c, q) / determinant;
        if (d > at_least && d < at_most) { *distance = d; return 1; }
        return 0;
    }
    Span inside = span(s->low, s->high, ray, inverse(ray));
    if (inside.enter > inside.leave) return 0;
    double d = inside.enter > at_least ? inside.enter : inside.leave;
    if (d > at_least && d < at_most) { *distance = d; return 1; }
    return 0;
}

static Vec3 normal_at(const Solid *s, Vec3 point) {
    if (s->kind == BALL) return divided(minus(point, s->center), s->radius);
    if (s->kind == FACET) return s->normal;
    double best = FAR;
    Vec3 normal = ZERO;
    for (int axis = 0; axis < 3; axis++) {
        double to_low = fabs(along(point, axis) - along(s->low, axis));
        if (to_low < best) { best = to_low; normal = negate(axis_vector(axis)); }
        double to_high = fabs(along(point, axis) - along(s->high, axis));
        if (to_high < best) { best = to_high; normal = axis_vector(axis); }
    }
    return normal;
}

/* -------------------------------------------------------------------- Bvh.pst */

#define LEAF_SIZE 2

typedef struct {
    int is_leaf;
    Bounds bounds;
    int first, count;   /* a leaf */
    int left, right;    /* a branch */
} Node;

typedef struct {
    Node *nodes; int node_count;
    int *order; int order_count;
} Tree;

static int grow(Tree *tree, const Bounds *boxes, const int *items, int count) {
    Bounds all = boxes[items[0]];
    Bounds middles = {center_of(all), center_of(all)};
    for (int k = 0; k < count; k++) {
        Bounds point = {center_of(boxes[items[k]]), center_of(boxes[items[k]])};
        all = join(all, boxes[items[k]]);
        middles = join(middles, point);
    }
    int index = tree->node_count++;
    Node *node = &tree->nodes[index];
    node->bounds = all;
    if (count <= LEAF_SIZE) {
        node->is_leaf = 1;
        node->first = tree->order_count;
        node->count = count;
        for (int k = 0; k < count; k++) tree->order[tree->order_count++] = items[k];
        return index;
    }
    int axis = longest_axis(middles);
    double middle = along(center_of(middles), axis);
    int *below = malloc(sizeof(int) * count), *above = malloc(sizeof(int) * count);
    int below_count = 0, above_count = 0;
    for (int k = 0; k < count; k++) {
        if (along(center_of(boxes[items[k]]), axis) < middle) below[below_count++] = items[k];
        else above[above_count++] = items[k];
    }
    if (below_count == 0 || above_count == 0) {
        below_count = count / 2;
        above_count = count - below_count;
        memcpy(below, items, sizeof(int) * below_count);
        memcpy(above, items + below_count, sizeof(int) * above_count);
    }
    int left = grow(tree, boxes, below, below_count);
    int right = grow(tree, boxes, above, above_count);
    node = &tree->nodes[index];
    node->is_leaf = 0;
    node->left = left;
    node->right = right;
    free(below);
    free(above);
    return index;
}

static Tree tree_of(const Solid *solids, int count) {
    Tree tree = {malloc(sizeof(Node) * 2 * count), 0, malloc(sizeof(int) * count), 0};
    Bounds *boxes = malloc(sizeof(Bounds) * count);
    int *items = malloc(sizeof(int) * count);
    for (int k = 0; k < count; k++) { boxes[k] = bounds_of(&solids[k]); items[k] = k; }
    grow(&tree, boxes, items, count);
    free(boxes);
    free(items);
    return tree;
}

typedef struct { int solid; double distance; } Hit;

static void search(const Tree *tree, int index, const Solid *solids, Ray ray, Vec3 inv, double at_least, Hit *best) {
    const Node *node = &tree->nodes[index];
    if (!meets(node->bounds, ray, inv, at_least, best->distance)) return;
    if (node->is_leaf) {
        for (int k = node->first; k < node->first + node->count; k++) {
            int solid = tree->order[k];
            double distance;
            if (distance_along(&solids[solid], ray, at_least, best->distance, &distance)) {
                best->solid = solid;
                best->distance = distance;
            }
        }
    } else {
        search(tree, node->left, solids, ray, inv, at_least, best);
        search(tree, node->right, solids, ray, inv, at_least, best);
    }
}

/* ---------------------------------------------- Matrices.pst and Cameras.pst */

typedef struct { double cells[4][4]; } Matrix;

static Matrix identity(void) {
    Matrix m;
    for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) m.cells[i][j] = i == j ? 1.0 : 0.0;
    return m;
}

static Matrix matrix_times(const Matrix *a, const Matrix *b) {
    Matrix product;
    for (int row = 0; row < 4; row++) {
        for (int column = 0; column < 4; column++) {
            double sum = 0.0;
            for (int k = 0; k < 4; k++) sum = sum + a->cells[row][k] * b->cells[k][column];
            product.cells[row][column] = sum;
        }
    }
    return product;
}

static void moved(const Matrix *m, const double v[4], double out[4]) {
    for (int row = 0; row < 4; row++) {
        double sum = 0.0;
        for (int column = 0; column < 4; column++) sum = sum + m->cells[row][column] * v[column];
        out[row] = sum;
    }
}

typedef struct { Matrix to_scene; Vec3 position; double half_height; } Lens;

static Lens lens(Vec3 position, Vec3 target, Vec3 up, double field_of_view) {
    Vec3 back = normalize(minus(position, target));
    Vec3 right = normalize(cross(up, back));
    Vec3 above = cross(back, right);
    Vec3 axes[3] = {right, above, back};
    Matrix move = identity(), turn = identity();
    move.cells[0][3] = position.x;
    move.cells[1][3] = position.y;
    move.cells[2][3] = position.z;
    for (int column = 0; column < 3; column++) {
        turn.cells[0][column] = axes[column].x;
        turn.cells[1][column] = axes[column].y;
        turn.cells[2][column] = axes[column].z;
    }
    Lens made;
    made.to_scene = matrix_times(&move, &turn);
    double origin[4] = {0.0, 0.0, 0.0, 1.0}, placed[4];
    moved(&made.to_scene, origin, placed);
    made.position = vec3(placed[0], placed[1], placed[2]);
    made.half_height = tan(field_of_view * 3.141592653589793 / 360.0);
    return made;
}

static Ray lens_ray(const Lens *lens, double across, double down, double aspect) {
    double in_camera[4] = {
        (2.0 * across - 1.0) * aspect * lens->half_height,
        (1.0 - 2.0 * down) * lens->half_height,
        -1.0,
        0.0,
    };
    double in_scene[4];
    moved(&lens->to_scene, in_camera, in_scene);
    Ray ray = {lens->position, normalize(vec3(in_scene[0], in_scene[1], in_scene[2]))};
    return ray;
}

/* ----------------------------------------------- Scenes.pst and Worlds.pst */

enum { DIFFUSE, METAL, GLASS, LIGHT };

typedef struct {
    int kind;
    Vec3 color;         /* diffuse and metal; the emission of a light */
    double roughness;   /* metal */
    double index;       /* glass */
} Material;

typedef struct {
    Lens lens;
    Vec3 sky;
    int max_bounces;
    Material *materials;
    Solid *solids;
    int *material_of;
    int solid_count;
    Tree tree;
} World;

/* JSON, as far as a scene needs it: a tree of values. */

typedef struct Json {
    char type;              /* 'n'umber, 's'tring, 'a'rray, 'o'bject, or '0' for the rest */
    double number;
    char *string;
    struct Json **items;
    char **keys;
    int count;
} Json;

static const char *json_at;

static void fail(const char *message) {
    fprintf(stderr, "lumen-c: %s\n", message);
    exit(1);
}

static void json_space(void) {
    while (*json_at == ' ' || *json_at == '\n' || *json_at == '\t' || *json_at == '\r') json_at++;
}

static char *json_string(void) {
    const char *start = ++json_at;
    while (*json_at != '"') {
        if (*json_at == 0 || *json_at == '\\') fail("a string this reader can't take");
        json_at++;
    }
    char *s = malloc(json_at - start + 1);
    memcpy(s, start, json_at - start);
    s[json_at - start] = 0;
    json_at++;
    return s;
}

static Json *json_value(void) {
    Json *v = calloc(1, sizeof(Json));
    json_space();
    if (*json_at == '{' || *json_at == '[') {
        char close = *json_at == '{' ? '}' : ']';
        v->type = *json_at == '{' ? 'o' : 'a';
        json_at++;
        json_space();
        while (*json_at != close) {
            v->items = realloc(v->items, sizeof(Json *) * (v->count + 1));
            v->keys = realloc(v->keys, sizeof(char *) * (v->count + 1));
            if (v->type == 'o') {
                v->keys[v->count] = json_string();
                json_space();
                if (*json_at++ != ':') fail("expected ':'");
            }
            v->items[v->count++] = json_value();
            json_space();
            if (*json_at == ',') { json_at++; json_space(); }
            else if (*json_at != close) fail("expected ',' or the end of a list or object");
        }
        json_at++;
    } else if (*json_at == '"') {
        v->type = 's';
        v->string = json_string();
    } else if (*json_at == '-' || (*json_at >= '0' && *json_at <= '9')) {
        char *end;
        v->type = 'n';
        v->number = strtod(json_at, &end);
        json_at = end;
    } else {
        v->type = '0';
        while (*json_at >= 'a' && *json_at <= 'z') json_at++;
    }
    return v;
}

static Json *member(const Json *object, const char *key) {
    for (int k = 0; k < object->count; k++) if (strcmp(object->keys[k], key) == 0) return object->items[k];
    return NULL;
}

static Json *needed(const Json *object, const char *key) {
    Json *v = member(object, key);
    if (v == NULL) { fprintf(stderr, "lumen-c: no '%s'\n", key); exit(1); }
    return v;
}

static double number_or(const Json *object, const char *key, double otherwise) {
    Json *v = member(object, key);
    return v != NULL ? v->number : otherwise;
}

static Vec3 triple(const Json *list) {
    if (list->type != 'a' || list->count != 3) fail("expected a list of 3 numbers");
    return vec3(list->items[0]->number, list->items[1]->number, list->items[2]->number);
}

static Vec3 triple_or(const Json *object, const char *key, Vec3 otherwise) {
    Json *v = member(object, key);
    return v != NULL ? triple(v) : otherwise;
}

static World world_of(const Json *scene) {
    World world;
    const Json *camera = needed(scene, "camera");
    world.lens = lens(
        triple(needed(camera, "position")),
        triple(needed(camera, "target")),
        triple_or(camera, "up", vec3(0.0, 1.0, 0.0)),
        number_or(camera, "field_of_view", 40.0));
    world.sky = triple_or(scene, "sky", ZERO);
    world.max_bounces = (int)number_or(scene, "max_bounces", 8.0);

    const Json *materials = needed(scene, "materials");
    world.materials = calloc(materials->count, sizeof(Material));
    for (int k = 0; k < materials->count; k++) {
        const char *kind = materials->items[k]->keys[0];
        const Json *m = materials->items[k]->items[0];
        Material *made = &world.materials[k];
        if (strcmp(kind, "Diffuse") == 0) {
            made->kind = DIFFUSE;
            made->color = triple(needed(m, "color"));
        } else if (strcmp(kind, "Metal") == 0) {
            made->kind = METAL;
            made->color = triple(needed(m, "color"));
            made->roughness = number_or(m, "roughness", 0.0);
        } else if (strcmp(kind, "Glass") == 0) {
            made->kind = GLASS;
            made->index = number_or(m, "index", 1.5);
        } else {
            made->kind = LIGHT;
            made->color = triple(needed(m, "emission"));
        }
    }

    const Json *shapes = needed(scene, "shapes");
    world.solid_count = shapes->count;
    world.solids = calloc(shapes->count, sizeof(Solid));
    world.material_of = calloc(shapes->count, sizeof(int));
    for (int k = 0; k < shapes->count; k++) {
        const char *kind = shapes->items[k]->keys[0];
        const Json *s = shapes->items[k]->items[0];
        Solid *made = &world.solids[k];
        const char *name = needed(s, "material")->string;
        world.material_of[k] = -1;
        for (int m = 0; m < materials->count; m++) if (strcmp(materials->keys[m], name) == 0) world.material_of[k] = m;
        if (world.material_of[k] < 0) fail("a shape of a material that the scene doesn't have");
        if (strcmp(kind, "Sphere") == 0) {
            made->kind = BALL;
            made->center = triple(needed(s, "center"));
            made->radius = needed(s, "radius")->number;
        } else if (strcmp(kind, "Triangle") == 0) {
            Vec3 a = triple(needed(s, "a"));
            made->kind = FACET;
            made->corner = a;
            made->edge_b = minus(triple(needed(s, "b")), a);
            made->edge_c = minus(triple(needed(s, "c")), a);
            made->normal = normalize(cross(made->edge_b, made->edge_c));
        } else {
            made->kind = BLOCK;
            made->low = triple(needed(s, "low"));
            made->high = triple(needed(s, "high"));
        }
    }
    world.tree = tree_of(world.solids, world.solid_count);
    return world;
}

/* ----------------------------------------------------------------- Tracer.pst */

static Vec3 random_direction(Generator *random) {
    double z = 1.0 - 2.0 * random_real(random);
    double radius = sqrt(most(0.0, 1.0 - z * z));
    double angle = 2.0 * 3.141592653589793 * random_real(random);
    return vec3(radius * cos(angle), radius * sin(angle), z);
}

static Vec3 mirrored(Vec3 v, Vec3 normal) { return minus(v, scaled(normal, 2.0 * dot(v, normal))); }

static Vec3 bent(Vec3 v, Vec3 normal, double ratio, double cosine) {
    Vec3 across = scaled(plus(v, scaled(normal, cosine)), ratio);
    Vec3 along_normal = scaled(normal, -sqrt(fabs(1.0 - dot(across, across))));
    return normalize(plus(across, along_normal));
}

static double reflectance(double cosine, double ratio) {
    double head = (1.0 - ratio) / (1.0 + ratio);
    double straight = head * head;
    double away = 1.0 - cosine;
    return straight + (1.0 - straight) * away * away * away * away * away;
}

/* Whether the ray goes on; if so, *next is how and *tint what it is seen through. */
static int bounce(const Material *material, Ray ray, Vec3 point, Vec3 outward, Generator *random, Ray *next, Vec3 *tint) {
    int entering = dot(ray.direction, outward) < 0.0;
    Vec3 facing = entering ? outward : negate(outward);
    Vec3 direction;
    if (material->kind == DIFFUSE) {
        Vec3 scattered = plus(facing, random_direction(random));
        direction = dot(scattered, scattered) < 1.0e-12 ? facing : normalize(scattered);
        *tint = material->color;
    } else if (material->kind == METAL) {
        Vec3 blur = scaled(random_direction(random), material->roughness);
        direction = normalize(plus(mirrored(ray.direction, facing), blur));
        if (dot(direction, facing) <= 0.0) return 0;
        *tint = material->color;
    } else if (material->kind == GLASS) {
        double ratio = entering ? 1.0 / material->index : material->index;
        double cosine = least(-dot(ray.direction, facing), 1.0);
        double sine_beyond = ratio * ratio * (1.0 - cosine * cosine);
        if (sine_beyond > 1.0 || random_real(random) < reflectance(cosine, ratio)) direction = mirrored(ray.direction, facing);
        else direction = bent(ray.direction, facing, ratio, cosine);
        *tint = WHITE;
    } else {
        return 0;
    }
    next->origin = point;
    next->direction = direction;
    return 1;
}

static Vec3 light(const World *world, Ray ray, Generator *random) {
    Vec3 found = ZERO;
    Vec3 filter = WHITE;
    for (int b = 1; b <= world->max_bounces; b++) {
        Hit hit = {-1, FAR};
        search(&world->tree, 0, world->solids, ray, inverse(ray), NEAR, &hit);
        if (hit.solid < 0) return plus(found, tinted(filter, world->sky));
        Vec3 point = ray_at(ray, hit.distance);
        Vec3 outward = normal_at(&world->solids[hit.solid], point);
        const Material *material = &world->materials[world->material_of[hit.solid]];
        if (material->kind == LIGHT) return plus(found, tinted(filter, material->color));
        Ray next;
        Vec3 tint;
        if (!bounce(material, ray, point, outward, random, &next, &tint)) return found;
        filter = tinted(filter, tint);
        ray = next;
    }
    return found;
}

/* ----------------------------------------------- Images.pst and Rendering.pst */

#define TILE_SIZE 16

static unsigned char to_byte(float stored) {
    double shown = stored;
    if (!(shown > 0.0)) return 0;
    if (shown >= 1.0) return 255;
    return (unsigned char)trunc(pow(shown, 1.0 / 2.2) * 255.0 + 0.5);
}

/* Fills `bytes`, three for each pixel, tile after tile, each with its own random numbers. */
static void render(const World *world, int width, int height, int samples, int64_t seed, unsigned char *bytes) {
    Generator seeds = generator(seed);
    double aspect = (double)width / (double)height;
    for (int top = 0; top < height; top += TILE_SIZE) {
        for (int left = 0; left < width; left += TILE_SIZE) {
            int tile_width = TILE_SIZE < width - left ? TILE_SIZE : width - left;
            int tile_height = TILE_SIZE < height - top ? TILE_SIZE : height - top;
            Generator random = generator((int64_t)(next_bits(&seeds) >> 1));
            for (int y = top; y < top + tile_height; y++) {
                for (int x = left; x < left + tile_width; x++) {
                    Vec3 sum = ZERO;
                    for (int sample = 1; sample <= samples; sample++) {
                        double across = ((double)x + random_real(&random)) / (double)width;
                        double down = ((double)y + random_real(&random)) / (double)height;
                        sum = plus(sum, light(world, lens_ray(&world->lens, across, down, aspect), &random));
                    }
                    Vec3 mean = divided(sum, (double)samples);
                    unsigned char *pixel = bytes + 3 * (y * width + x);
                    pixel[0] = to_byte((float)mean.x);
                    pixel[1] = to_byte((float)mean.y);
                    pixel[2] = to_byte((float)mean.z);
                }
            }
        }
    }
}

/* -------------------------------------------------------------------- Png.pst */

static uint32_t crc_of(uint32_t crc, const unsigned char *data, size_t count) {
    for (size_t k = 0; k < count; k++) {
        crc ^= data[k];
        for (int bit = 0; bit < 8; bit++) crc = (crc >> 1) ^ (0xEDB88320u & (0u - (crc & 1)));
    }
    return crc;
}

static void write_number(FILE *file, uint32_t x) {
    unsigned char b[4] = {x >> 24, x >> 16, x >> 8, x};
    fwrite(b, 1, 4, file);
}

static void write_chunk(FILE *file, const char *kind, const unsigned char *data, size_t count) {
    write_number(file, (uint32_t)count);
    fwrite(kind, 1, 4, file);
    fwrite(data, 1, count, file);
    write_number(file, ~crc_of(crc_of(0xFFFFFFFFu, (const unsigned char *)kind, 4), data, count));
}

/* The rows go into the file as they are, in "stored" blocks of zlib: no compression. */
static void write_png(const char *name, int width, int height, const unsigned char *bytes) {
    size_t row_length = (size_t)width * 3 + 1, raw_count = row_length * height;
    unsigned char *raw = malloc(raw_count);
    for (int y = 0; y < height; y++) {
        raw[y * row_length] = 0;
        memcpy(raw + y * row_length + 1, bytes + (size_t)y * width * 3, row_length - 1);
    }
    unsigned char *packed = malloc(raw_count + raw_count / 65535 * 5 + 16);
    size_t at = 0;
    uint32_t a = 1, b = 0;
    packed[at++] = 0x78;
    packed[at++] = 0x01;
    for (size_t from = 0; from < raw_count; from += 65535) {
        size_t count = raw_count - from < 65535 ? raw_count - from : 65535;
        packed[at++] = from + count == raw_count;
        packed[at++] = count & 255;
        packed[at++] = count >> 8;
        packed[at++] = ~count & 255;
        packed[at++] = (~count >> 8) & 255;
        memcpy(packed + at, raw + from, count);
        at += count;
    }
    for (size_t k = 0; k < raw_count; k++) { a = (a + raw[k]) % 65521; b = (b + a) % 65521; }
    packed[at++] = b >> 8;
    packed[at++] = b;
    packed[at++] = a >> 8;
    packed[at++] = a;

    FILE *file = fopen(name, "wb");
    if (file == NULL) { perror(name); exit(1); }
    unsigned char header[13] = {width >> 24, width >> 16, width >> 8, width, height >> 24, height >> 16, height >> 8, height, 8, 2, 0, 0, 0};
    fwrite("\x89PNG\r\n\x1a\n", 1, 8, file);
    write_chunk(file, "IHDR", header, 13);
    write_chunk(file, "IDAT", packed, at);
    write_chunk(file, "IEND", NULL, 0);
    fclose(file);
    free(raw);
    free(packed);
}

/* ------------------------------------------------------------------ Lumen.pst */

int main(int argc, char **argv) {
    const char *scene = NULL, *output = "out.png";
    int width = 320, height = 240, samples = 16;
    int64_t seed = 1;
    for (int k = 1; k < argc; k++) {
        if (strcmp(argv[k], "-o") == 0 && k + 1 < argc) output = argv[++k];
        else if (strcmp(argv[k], "--seed") == 0 && k + 1 < argc) seed = atoll(argv[++k]);
        else if (strcmp(argv[k], "--samples") == 0 && k + 1 < argc) samples = atoi(argv[++k]);
        else if (strcmp(argv[k], "--size") == 0 && k + 1 < argc) {
            if (sscanf(argv[++k], "%dx%d", &width, &height) != 2) fail("--size is a width and a height, as in 320x240");
        } else if (argv[k][0] != '-' && scene == NULL) scene = argv[k];
        else fail("usage: lumen-c scene.json -o out.png [--seed N] [--samples N] [--size WxH]");
    }
    if (scene == NULL || width < 1 || height < 1 || samples < 1) fail("usage: lumen-c scene.json -o out.png [--seed N] [--samples N] [--size WxH]");

    FILE *file = fopen(scene, "rb");
    if (file == NULL) { perror(scene); return 1; }
    fseek(file, 0, SEEK_END);
    long size = ftell(file);
    rewind(file);
    char *text = malloc(size + 1);
    if (fread(text, 1, size, file) != (size_t)size) fail("can't read the scene");
    text[size] = 0;
    fclose(file);
    json_at = text;
    World world = world_of(json_value());

    unsigned char *bytes = malloc((size_t)width * height * 3);
    struct timespec started, ended;
    clock_gettime(CLOCK_MONOTONIC, &started);
    render(&world, width, height, samples, seed, bytes);
    clock_gettime(CLOCK_MONOTONIC, &ended);
    write_png(output, width, height, bytes);
    printf("%s: %dx%d, %d samples, seed %lld\n", output, width, height, samples, (long long)seed);
    printf("rendered in %ld ms\n", (long)((ended.tv_sec - started.tv_sec) * 1000 + (ended.tv_nsec - started.tv_nsec) / 1000000));
    return 0;
}
