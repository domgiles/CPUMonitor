package com.dom.cpumonitor;

/**
 * One reading of a host. CPU figures are percentages of the whole machine; disk and swap are megabytes a second.
 * NaN marks a figure the operating system doesn't give.
 * @param runQueue threads running or waiting for a CPU
 * @param blocked threads held up by I/O
 */
record Sample(long time,double user,double system,double ioWait,double stolen,double read,double write,
              double memory,double swapIn,double swapOut,double swapUsedMb,double runQueue,double blocked) {
    /** Doing work: waiting for I/O leaves a CPU free, so it isn't counted. */
    double busy() { return user+system+or0(stolen); }
    static double or0(double value) { return Double.isNaN(value) ? 0 : value; }
}
