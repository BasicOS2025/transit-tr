package org.transittr;
public final class NavigationLearningModelTest {
 public static void main(String[] args){
  if(NavigationLearningModel.allowed(false,true,true)||NavigationLearningModel.allowed(true,false,true)||NavigationLearningModel.allowed(true,true,false)||!NavigationLearningModel.allowed(true,true,true))throw new AssertionError("learning gate");
  if(NavigationLearningModel.walkSample(1.2,30,1.2,true)>=0||NavigationLearningModel.walkSample(6,5,6,true)>=0||NavigationLearningModel.walkSample(1.2,5,1.2,false)>=0)throw new AssertionError("bad GPS");
  double sample=NavigationLearningModel.walkSample(1.4,5,1.4,true);if(Math.abs(sample-1.4)>.001)throw new AssertionError("walk sample");
  double v=0;for(int n=0;n<5;n++)v=NavigationLearningModel.update(v,n,sample);
  if(NavigationLearningModel.selected(v,4,1.2,.6,1.8)!=1.2||Math.abs(NavigationLearningModel.selected(v,5,1.2,.6,1.8)-1.4)>.001)throw new AssertionError("minimum evidence");
  if(NavigationLearningModel.transferExtra(240,120,1.2)!=140||NavigationLearningModel.rideRatio(180,120)!=1.5||NavigationLearningModel.rideRatio(5,120)>=0)throw new AssertionError("bounded estimates");
  if(JourneyPlanner.boardingReady(0,120,true,1,120)!=240000)throw new AssertionError("personal boarding time");
  System.out.println("Navigation learning gate and bounded estimates passed");
 }
}
