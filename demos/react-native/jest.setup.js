/* eslint-env jest */
// There is no native code in Jest, so stand in for the Konitor native module: event
// properties (`onCpu`, ...) return a subscription, and every other member is a no-op.
const {TurboModuleRegistry} = require('react-native');

const mockKonitorModule = new Proxy(
  {},
  {
    get: (members, name) => {
      members[name] ??= /^on[A-Z]/.test(String(name))
        ? jest.fn(() => ({remove: jest.fn()}))
        : jest.fn();
      return members[name];
    },
  },
);

const getEnforcing = TurboModuleRegistry.getEnforcing;
jest
  .spyOn(TurboModuleRegistry, 'getEnforcing')
  .mockImplementation(name =>
    name === 'KonitorModule' ? mockKonitorModule : getEnforcing(name),
  );
