#
# SPDX-License-Identifier: MIT
#
# The backend's engine: the graphics card, PyTorch on it, and real answers from
# the model server. The last two need a model in /data/models.

import json
import shlex

from oeqa.runtime.case import OERuntimeTestCase
from oeqa.runtime.decorator.package import OEHasPackage
from oeqa.core.decorator.depends import OETestDepends

# Runs on the backend itself, so the API key never leaves it.
CHAT = '''
import json, re, sys, urllib.request
key = re.search(r"^api_key: *(\\S+)", open("/data/tabbyapi/api_tokens.yml").read(), re.M)[1].strip("'")
request = urllib.request.Request("http://127.0.0.1:5000/v1/chat/completions", sys.argv[1].encode(),
    {"Authorization": "Bearer " + key, "Content-Type": "application/json"})
print(json.load(urllib.request.urlopen(request, timeout=900))["choices"][0]["message"]["content"])
'''


class EngineTest(OERuntimeTestCase):

    @OETestDepends(['ssh.SSHTest.test_ssh'])
    @OEHasPackage(['nvidia-driver'])
    def test_graphics_card(self):
        status, _ = self.target.run('grep -q 0x10de /sys/bus/pci/devices/*/vendor')
        if status:
            self.skipTest('No NVIDIA card, as in a virtual machine')
        status, output = self.target.run('nvidia-smi --query-gpu=name,driver_version,memory.total --format=csv,noheader')
        self.assertEqual(status, 0, output)

    @OETestDepends(['engine.EngineTest.test_graphics_card'])
    @OEHasPackage(['python3-torch'])
    def test_pytorch(self):
        code = 'import torch; x = torch.randn(999, 999, device="cuda"); assert (x @ x).isfinite().all()'
        status, output = self.target.run('python3 -c ' + shlex.quote(code))
        self.assertEqual(status, 0, output)

    def _chat(self, prompt, max_tokens):
        body = {'model': 'symon', 'max_tokens': max_tokens, 'temperature': 0,
                'template_vars': {'enable_thinking': False},
                'messages': [{'role': 'user', 'content': prompt}]}
        status, output = self.target.run(
            'python3 -c %s %s' % (shlex.quote(CHAT), shlex.quote(json.dumps(body))), timeout=900)
        self.assertEqual(status, 0, output)
        return output

    @OETestDepends(['engine.EngineTest.test_pytorch'])
    @OEHasPackage(['symon-tabbyapi'])
    def test_chat(self):
        status, _ = self.target.run('ls /data/models | grep -q .')
        if status:
            self.skipTest('No model in /data/models')
        # The first start also compiles the model's GPU code.
        status, output = self.target.run(
            'for i in $(seq 180); do curl -fsS http://127.0.0.1:5000/health && exit 0; sleep 5; done; '
            'journalctl -b -u symon-tabbyapi | tail -n 25; exit 1', timeout=1000)
        self.assertEqual(status, 0, output)
        self.assertTrue(self._chat('Say hello in five words.', 512).strip(), 'The answer was empty')

    @OETestDepends(['engine.EngineTest.test_chat'])
    def test_long_prompt(self):
        # A fact hidden in a prompt far longer than 2,048 tokens.
        lines = ['Log %d: panel %d checked, breaker %d normal, no action needed.' % (i, i % 42, i % 20)
                 for i in range(600)]
        lines.insert(200, 'Log note: the access code for the north panel is 7319-KILO.')
        question = '\n\nWhat is the access code for the north panel? Reply with the code only.'
        self.assertIn('7319-KILO', self._chat('\n'.join(lines) + question, 64))
