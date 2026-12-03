"""Asset acceptance checks; an accepted concept is not a game integration test."""
import json, math, unittest
from pathlib import Path

ROOT = Path(__file__).parent

class RedesignAssets(unittest.TestCase):
    def test_both_full_forms_have_tall_body_bounds(self):
        for name in ('wood_human', 'susanoo_6'):
            with self.subTest(name=name):
                manifest = ROOT / (name + '.mesh.json')
                self.assertTrue(manifest.exists(), 'New polygon mesh has not been produced: ' + name)
                data = json.loads(manifest.read_text())
                bounds = data['body_bounds']
                size = [bounds[1][i] - bounds[0][i] for i in range(3)]
                self.assertGreaterEqual(size[2] / size[0], 1.8)
                self.assertLessEqual(size[2] / size[0], 2.25)
                self.assertGreater(data['triangles'], 1000)
                self.assertLess(data['triangles'], 50000)

    def test_uv_normals_and_bone_bindings(self):
        for name in ('wood_human', 'susanoo_6'):
            with self.subTest(name=name):
                manifest = ROOT / (name + '.mesh.json')
                self.assertTrue(manifest.exists(), 'No mesh to validate: ' + name)
                data = json.loads(manifest.read_text())
                bones = {b['name'] for b in data['bones']}
                for part in data['parts']:
                    self.assertIn(part['bone'], bones)
                    for vertex in part['vertices']:
                        self.assertEqual(len(vertex), 8)
                        self.assertTrue(all(math.isfinite(v) for v in vertex))
                        self.assertTrue(all(0 <= v <= 1 for v in vertex[6:]))
                        self.assertAlmostEqual(sum(v*v for v in vertex[3:6]), 1, places=3)
                self.assertTrue((ROOT / (name + '.blend')).exists())

    def test_wood_nose_is_short_and_pilot_attachment_is_explicit(self):
        path = ROOT / 'wood_human.mesh.json'
        self.assertTrue(path.exists(), 'No shortened nose has been modeled yet')
        data = json.loads(path.read_text())
        self.assertLessEqual(data['nose_projection'], 6)
        self.assertIn('pilot', data['attachments'])

    def test_editable_rig_has_authored_motion_clips(self):
        for name in ('wood_human', 'susanoo_6'):
            path = ROOT / (name + '.motion.json')
            self.assertTrue(path.exists(), 'No authored motion clips: ' + name)
            data = json.loads(path.read_text())
            self.assertEqual(data['fps'], 20)
            for clip in ('idle','walk','left_punch','right_punch','dive_prepare','dive','recover','jump','wingbeat','glide','landing'):
                self.assertIn(clip, data['clips'])
                self.assertGreater(len(data['clips'][clip]['keys']), 1)

    def test_punch_can_close_fingers_instead_of_hitting_with_flat_palm(self):
        for name in ('wood_human','susanoo_6'):
            data=json.loads((ROOT/(name+'.mesh.json')).read_text())
            bones={b['name'] for b in data['bones']}
            motion=json.loads((ROOT/(name+'.motion.json')).read_text())
            for side in ('left','right'):
                for finger in range(4):
                    key='finger_'+side+'_'+str(finger)
                    self.assertIn(key,bones)
                    self.assertGreater(abs(motion['clips'][side+'_punch']['keys']['6'][key][0]),45)

if __name__ == '__main__':
    unittest.main()
