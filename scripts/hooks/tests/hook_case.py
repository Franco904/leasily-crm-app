import os
import tempfile
import unittest

from preToolUse import pre_tool_use


class HookCase(unittest.TestCase):
    """Projeto e scratchpad descartáveis, com um `build/` e um `app/src` plantados."""

    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        root = os.path.realpath(directory.name)
        self.project_dir = os.path.join(root, "projeto")
        self.scratchpad_dir = os.path.join(root, "scratchpad")
        for path in ("app/build/tmp", "app/src", "build"):
            os.makedirs(os.path.join(self.project_dir, path))
        os.makedirs(os.path.join(self.scratchpad_dir, "saida"))

    def respond_bash(self, command, tool_name="Bash", cwd=None):
        return self.respond(tool_name, {"command": command}, cwd)

    def respond(self, tool_name, tool_input, cwd=None):
        payload = {
            "tool_name": tool_name,
            "tool_input": tool_input,
            "cwd": cwd or self.project_dir,
            "scratchpad_dir": self.scratchpad_dir,
        }
        return pre_tool_use.respond(payload, self.project_dir)

    def assert_denied(self, *commands):
        for command in commands:
            with self.subTest(command=command):
                self.assertIsNotNone(self.respond_bash(command))

    def assert_allowed(self, *commands):
        for command in commands:
            with self.subTest(command=command):
                self.assertIsNone(self.respond_bash(command))
