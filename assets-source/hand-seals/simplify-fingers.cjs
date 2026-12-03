// One-time mechanical migration: preserve authored poses and stable Blockbench IDs.
const fs = require('node:fs');
const path = require('node:path');
const root = path.resolve(__dirname, '../..');
const resource = path.join(root, 'src/main/resources/assets/naruto_shinobi_nations');
const files = [path.join(resource, 'geo/hand_seals.geo.json'),
    path.join(resource, 'animations/hand_seals.animation.json'),
    path.join(__dirname, 'hand_seals.bbmodel')];
const backup = path.join(root, '../Naruto_Hand_Seals_Backup_20261018/straight-fingers-original');
fs.mkdirSync(backup, {recursive: true});
for (const file of files) fs.copyFileSync(file, path.join(backup, path.basename(file)), fs.constants.COPYFILE_EXCL);
const [geo, animation, project] = files.map(file => JSON.parse(fs.readFileSync(file, 'utf8')));
const oldBones = geo['minecraft:geometry'][0].bones;
if (!oldBones.some(b => b.name.endsWith('_distal'))) throw Error('Migration already applied');
const kept = oldBones.filter(b => !/_distal$|_(ring|little)_/.test(b.name));
const rename = name => name.replace(/_proximal$/, '');
const oldGroups = new Map(project.groups.map(g => [g.name, g]));
const nodeMap = new Map();
function visit(nodes) { for (const node of nodes) if (typeof node !== 'string') { nodeMap.set(node.uuid, node); visit(node.children); } }
visit(project.outliner);
const oldElements = new Map(project.elements.map(e => [e.uuid, e]));
const groups = [], elements = [], nodes = new Map();
for (const bone of kept) {
    const oldName = bone.name, group = oldGroups.get(oldName), node = nodeMap.get(group.uuid);
    const oldCube = node.children.find(c => typeof c === 'string');
    bone.name = rename(bone.name);
    if (bone.parent) bone.parent = rename(bone.parent);
    if (/_proximal$/.test(oldName)) {
        const right = oldName.startsWith('right_');
        const thumb = oldName.includes('_thumb_');
        const center = (thumb ? 3.35 : oldName.includes('_index_') ? 4.2 : 5.8) * (right ? 1 : -1);
        const width = thumb ? 1 : 1.28, length = thumb ? 1.65 : 2.05, depth = thumb ? 1.25 : 1.5;
        const top = thumb ? 13.85 : 13.35;
        bone.pivot = [center, top, 0];
        bone.cubes = [{origin: [center-width/2, top-length, -depth/2], size: [width,length,depth], uv: right ? [44,29] : [36,60]}];
    }
    group.name = bone.name;
    group.origin = bone.pivot;
    group.children = [];
    groups.push(group);
    node.children = [];
    nodes.set(bone.name, node);
    if (bone.cubes) {
        const cube = bone.cubes[0], element = oldElements.get(oldCube);
        element.name = bone.name + '_cube';
        element.from = cube.origin;
        element.to = cube.origin.map((n,i) => n + cube.size[i]);
        element.origin = bone.pivot;
        element.uv_offset = cube.uv;
        const [u,v] = cube.uv, [w,h,d] = cube.size;
        const faces = {north:[u+d,v+d,u+d+w,v+d+h], east:[u,v+d,u+d,v+d+h],
            south:[u+2*d+w,v+d,u+2*d+2*w,v+d+h], west:[u+d+w,v+d,u+2*d+w,v+d+h],
            up:[u+d+w,v+d,u+d,v], down:[u+d+2*w,v,u+d+w,v+d]};
        for (const [face,uv] of Object.entries(faces)) element.faces[face] = {uv};
        elements.push(element);
        node.children.push(element.uuid);
    }
}
for (const bone of kept) if (bone.parent) nodes.get(bone.parent).children.push(nodes.get(bone.name));
project.groups = groups;
project.elements = elements;
project.outliner = kept.filter(b => !b.parent).map(b => nodes.get(b.name));
geo['minecraft:geometry'][0].bones = kept;
const keptNames = new Set(kept.map(b => b.name));
for (const clip of Object.values(animation.animations)) {
    clip.bones = Object.fromEntries(Object.entries(clip.bones)
        .filter(([name]) => keptNames.has(rename(name))).map(([name,pose]) => [rename(name),pose]));
}
const keptIds = new Set(groups.map(g => g.uuid));
for (const clip of project.animations) {
    clip.animators = Object.fromEntries(Object.entries(clip.animators).filter(([id]) => keptIds.has(id)));
    for (const animator of Object.values(clip.animators)) animator.name = rename(animator.name);
}
for (const [index, value] of [geo,animation,project].entries()) fs.writeFileSync(files[index], JSON.stringify(value,null,2)+'\n');
console.log('Migrated to three straight single-piece fingers per hand; original assets backed up at '+backup);
