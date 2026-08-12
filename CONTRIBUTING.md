# Contributing to MSP-LaunchPads

Contributions, bug reports and documentation improvements are welcome.

## Development requirements

- Java 21
- Maven 3.9 or newer
- Git

## Workflow

1. Fork the repository.
2. Create a focused branch.
3. Keep changes small and explain why they are needed.
4. Run `mvn clean verify`.
5. Open a pull request with reproduction and testing details.

## Code guidelines

- Keep the plugin compatible with the supported server versions.
- Do not add required dependencies without a clear reason.
- Avoid blocking file or network work on the main server thread.
- Add tests for behavior changes when practical.
- Preserve existing configuration keys unless a migration is provided.
- Use English for source code, defaults and public documentation.

By contributing, you agree that your contribution is distributed under the MIT License.
