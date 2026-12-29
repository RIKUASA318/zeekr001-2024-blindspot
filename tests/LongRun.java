package com.zeekrview.parked;

/** Eight hours of synthetic timestamps, with no actual waiting, camera or vehicle. */
public class LongRun {
    public static void main(String[] args){
        for(int hold:new int[]{800,1000,1500,2000}){
            TurnLogic signal=new TurnLogic(hold);
            int cycles=0;
            for(long t=0;t<8*3600_000L;t+=80){
                int phase=(int)(t%12000);
                int raw=phase>=1600&&phase<4000?1:phase>=6400&&phase<8000?2:phase>=8000&&phase<9000?3:0;
                if(phase>=9600&&phase<10400){
                    if(phase>=10160)assert signal.decision(t)==-1;
                    continue;
                }
                if(raw==1&&phase%800>=400)raw=0;
                signal.sample(raw&1,raw>>1,t,"");
                int side=signal.decision(t);
                if(phase>=1680&&phase<4000)assert side==1;
                if(phase>=6080&&phase<6400)assert side==0;
                if(phase>=6480&&phase<8000)assert side==2;
                if(phase>=8000&&phase<9600)assert side==0;
                if(phase==11920){assert side==0;cycles++;}
            }
            assert cycles==2400;
            System.out.println("PASS simulated 8h at 80ms, hold="+hold+"ms, "+cycles+" cycles");
        }
    }
}
