import importlib.util
from pathlib import Path
import sys
import types
import unittest
from unittest import mock


ROOT = Path(__file__).resolve().parents[2]


def load_runtime_test():
    modules = {
        name: types.ModuleType(name)
        for name in (
            'oeqa', 'oeqa.runtime', 'oeqa.runtime.case', 'oeqa.core',
            'oeqa.core.decorator', 'oeqa.core.decorator.depends', 'oeqa.core.decorator.data',
        )
    }
    modules['oeqa.runtime.case'].OERuntimeTestCase = unittest.TestCase

    def decorator(*args, **kwargs):
        return lambda function: function

    modules['oeqa.core.decorator.depends'].OETestDepends = decorator
    modules['oeqa.core.decorator.data'].skipIfNotInDataVar = decorator
    modules['oeqa.core.decorator.data'].skipIfNotMachine = decorator
    spec = importlib.util.spec_from_file_location(
        'symon_runtime', ROOT / 'meta-symon/lib/oeqa/runtime/cases/symon.py')
    module = importlib.util.module_from_spec(spec)
    with mock.patch.dict(sys.modules, modules):
        spec.loader.exec_module(module)
    return module.SymonTest


class ListeningPortsRegressionTest(unittest.TestCase):
    def run_check(self, status, output):
        case = load_runtime_test()('test_listening_ports')
        case.target = mock.Mock()
        case.target.run.return_value = (status, output)
        case.td = {'SYMON_LISTEN_PORTS': '22222'}
        case.test_listening_ports()
        case.target.run.assert_called_once_with('ss -Hltn')

    def test_ss_failure_fails_the_test(self):
        with self.assertRaisesRegex(AssertionError, 'ss failed'):
            self.run_check(1, 'ss failed')

    def test_checks_only_non_loopback_local_ports(self):
        self.run_check(0, 'LISTEN 0 128 127.0.0.1:80 0.0.0.0:*\n'
                          'LISTEN 0 128 [::1]:81 [::]:*\n'
                          'LISTEN 0 128 [::]:22222 [::]:*\n')
        self.run_check(0, '')
        with self.assertRaisesRegex(AssertionError, '8080'):
            self.run_check(0, 'LISTEN 0 128 0.0.0.0:8080 0.0.0.0:*\n')


if __name__ == '__main__':
    unittest.main()
