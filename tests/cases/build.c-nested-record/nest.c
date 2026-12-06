typedef struct { double re, im; } D2;
typedef struct { D2 d; } Nest;
double take_nest(Nest n) { return n.d.re * 10 + n.d.im; }
Nest make_nest(double k) { Nest n = {{k, k + 1}}; return n; }
double call_nest(double (*f)(Nest), double k) { Nest n = {{k, k + 1}}; return f(n); }
double pass_back(Nest (*f)(Nest), double k) { Nest n = {{k, 2}}; Nest p = f(n); return p.d.re * 10 + p.d.im; }
