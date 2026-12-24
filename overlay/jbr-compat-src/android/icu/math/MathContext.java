/*
 * Copyright (C) 2016 and later: Unicode, Inc. and others. License & terms of use: http://www.unicode.org/copyright.html
 * jbr [compat API 24]: Android 10 file, comments removed
 */
package android.icu.math;

public final class MathContext implements java.io.Serializable{
 public static final int PLAIN=0;

 public static final int SCIENTIFIC=1;

 public static final int ENGINEERING=2;

 public static final int ROUND_CEILING=2;

 public static final int ROUND_DOWN=1;

 public static final int ROUND_FLOOR=3;

 public static final int ROUND_HALF_DOWN=5;

 public static final int ROUND_HALF_EVEN=6;

 public static final int ROUND_HALF_UP=4;

 public static final int ROUND_UNNECESSARY=7;

 public static final int ROUND_UP=0;

 int digits;

 int form;

 boolean lostDigits;

 int roundingMode;

 private static final int DEFAULT_FORM=SCIENTIFIC;
 private static final int DEFAULT_DIGITS=9;
 private static final boolean DEFAULT_LOSTDIGITS=false;
 private static final int DEFAULT_ROUNDINGMODE=ROUND_HALF_UP;

 private static final int MIN_DIGITS=0;
 private static final int MAX_DIGITS=999999999;

 private static final int ROUNDS[]=new int[]{ROUND_HALF_UP,ROUND_UNNECESSARY,ROUND_CEILING,ROUND_DOWN,ROUND_FLOOR,ROUND_HALF_DOWN,ROUND_HALF_EVEN,ROUND_UP};

 private static final java.lang.String ROUNDWORDS[]=new java.lang.String[]{"ROUND_HALF_UP","ROUND_UNNECESSARY","ROUND_CEILING","ROUND_DOWN","ROUND_FLOOR","ROUND_HALF_DOWN","ROUND_HALF_EVEN","ROUND_UP"};

 private static final long serialVersionUID=7163376998892515376L;

 public static final android.icu.math.MathContext DEFAULT=new android.icu.math.MathContext(DEFAULT_DIGITS,DEFAULT_FORM,DEFAULT_LOSTDIGITS,DEFAULT_ROUNDINGMODE);

 public MathContext(int setdigits){
  this(setdigits,DEFAULT_FORM,DEFAULT_LOSTDIGITS,DEFAULT_ROUNDINGMODE);
  return;}

 public MathContext(int setdigits,int setform){
  this(setdigits,setform,DEFAULT_LOSTDIGITS,DEFAULT_ROUNDINGMODE);
  return;}

 public MathContext(int setdigits,int setform,boolean setlostdigits){
  this(setdigits,setform,setlostdigits,DEFAULT_ROUNDINGMODE);
  return;}

 public MathContext(int setdigits,int setform,boolean setlostdigits,int setroundingmode){super();

  if (setdigits!=DEFAULT_DIGITS)
   {
    if (setdigits<MIN_DIGITS)
     throw new java.lang.IllegalArgumentException("Digits too small:"+" "+setdigits);
    if (setdigits>MAX_DIGITS)
     throw new java.lang.IllegalArgumentException("Digits too large:"+" "+setdigits);
   }
  {
  if (setform==SCIENTIFIC){
  }else if (setform==ENGINEERING){
  }else if (setform==PLAIN){
  }else{
   throw new java.lang.IllegalArgumentException("Bad form value:"+" "+setform);
  }
  }
  if ((!(isValidRound(setroundingmode))))
   throw new java.lang.IllegalArgumentException("Bad roundingMode value:"+" "+setroundingmode);
  digits=setdigits;
  form=setform;
  lostDigits=setlostdigits;
  roundingMode=setroundingmode;
  return;}

 public int getDigits(){
  return digits;
  }

 public int getForm(){
  return form;
  }

 public boolean getLostDigits(){
  return lostDigits;
  }

 public int getRoundingMode(){
  return roundingMode;
  }

 public java.lang.String toString(){
  java.lang.String formstr=null;
  int r=0;
  java.lang.String roundword=null;
  {
  if (form==SCIENTIFIC)
   formstr="SCIENTIFIC";
  else if (form==ENGINEERING)
   formstr="ENGINEERING";
  else{
   formstr="PLAIN";
  }
  }
  {int $1=ROUNDS.length;r=0;r:for(;$1>0;$1--,r++){
   if (roundingMode==ROUNDS[r])
    {
     roundword=ROUNDWORDS[r];
     break r;
    }
   }
  }
  return "digits="+digits+" "+"form="+formstr+" "+"lostDigits="+(lostDigits?"1":"0")+" "+"roundingMode="+roundword;
  }

 private static boolean isValidRound(int testround){
  int r=0;
  {int $2=ROUNDS.length;for(r=0;$2>0;$2--,r++){
   if (testround==ROUNDS[r])
    return true;
   }
  }
  return false;
  }
 }
