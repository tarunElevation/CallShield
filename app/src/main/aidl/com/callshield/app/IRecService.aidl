package com.callshield.app;
import android.os.ParcelFileDescriptor;
interface IRecService {
    void destroy() = 16777114;
    boolean start(in ParcelFileDescriptor pfd, int source) = 1;
    int stop() = 2;
}
