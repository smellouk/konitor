module.exports = {
  preset: '@react-native/jest-preset',
  // react-native-konitor is a link to ../../libs/ui/rn, which has no node_modules of its own.
  moduleDirectories: ['node_modules', '<rootDir>/node_modules'],
  setupFiles: ['<rootDir>/jest.setup.js'],
};
