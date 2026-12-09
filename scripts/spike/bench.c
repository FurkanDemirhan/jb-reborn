#include <stdio.h>
int main(void){ unsigned long long x=88172645463325252ULL, s=0; for(long i=0;i<400000000L;i++){ x^=x<<13; x^=x>>7; x^=x<<17; s+=x&0xff; } printf("%llu\n",s); return 0; }
