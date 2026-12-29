type Handler = (error: Error, isFatal?: boolean) => void;

const mockReportCrash = jest.fn();

jest.mock('../NativeKonitorModule', () => ({
  __esModule: true,
  default: {
    start: jest.fn(),
    stop: jest.fn(),
    reportCrash: (...args: unknown[]) => mockReportCrash(...args),
    reportJsMemory: jest.fn(),
    reportJsGc: jest.fn(),
  },
}));

import { Konitor } from '../Konitor';

describe('global error handler', () => {
  let current: Handler;
  const host: jest.Mock = jest.fn();

  beforeEach(() => {
    jest.useFakeTimers();
    mockReportCrash.mockClear();
    host.mockClear();
    current = host;
    (globalThis as unknown as { ErrorUtils: unknown }).ErrorUtils = {
      getGlobalHandler: () => current,
      setGlobalHandler: (handler: Handler) => {
        current = handler;
      },
    };
  });

  afterEach(() => {
    Konitor.stop();
    jest.useRealTimers();
  });

  it('reports a crash once after repeated start() calls', () => {
    Konitor.start();
    Konitor.start();

    current(new Error('boom'), true);

    expect(mockReportCrash).toHaveBeenCalledTimes(1);
    expect(host).toHaveBeenCalledTimes(1);
  });

  it('restores the host handler on stop()', () => {
    Konitor.start();
    Konitor.stop();

    expect(current).toBe(host);
  });

  it('keeps a handler that another library installed after start()', () => {
    Konitor.start();
    const ours = current;
    const other: Handler = (error, isFatal) => ours(error, isFatal);
    current = other;

    Konitor.stop();
    expect(current).toBe(other);

    Konitor.start();
    current(new Error('boom'), false);
    expect(mockReportCrash).toHaveBeenCalledTimes(1);

    current = ours; // let afterEach unhook
  });
});
