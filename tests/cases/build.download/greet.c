#ifdef _WIN32
__declspec(dllexport)
#endif
int greet(int x) { return x + 22; }
