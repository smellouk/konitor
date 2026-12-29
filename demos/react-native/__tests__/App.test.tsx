/**
 * @format
 */

import React from 'react';
import ReactTestRenderer from 'react-test-renderer';
import App from '../App';

beforeEach(() => jest.useFakeTimers());
afterEach(() => jest.useRealTimers());

test('renders and unmounts', async () => {
  let app: ReactTestRenderer.ReactTestRenderer | undefined;
  await ReactTestRenderer.act(() => {
    app = ReactTestRenderer.create(<App />);
  });
  expect(app?.toJSON()).not.toBeNull();
  await ReactTestRenderer.act(() => app?.unmount());
});
