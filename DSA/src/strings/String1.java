package strings;

import java.util.Arrays;

public class String1 {
	
	
	public static void main(String[] args) {
		
		System.out.println( lengthOfLongestSubstring("telltente"));
	}
	
	
	
	/**
	 * Longest substring without repeating characters - sliding window pattern
	 * 
	 * */
	  public static int lengthOfLongestSubstring(String s) {
	        int[] last = new int[256];          // ASCII; use 128/256 depending
	        Arrays.fill(last, -1);
	        
	        /**
	         * Instead of int[] we can use hashMap
	         * Map<Character,Integer> map = new hashmap<>();
	         * 
	         * if(map.containsKey(c)){
	         *  window = Math.max(window, map.get(c)+1)
	         * }
	         * 
	         * map.put(c, index)
	         * 
	         * */

	        int window = 0, best = 0;

	        for (int index = 0; index < s.length(); index++) {
	            char c = s.charAt(index);

	            // if seen inside current window, move left
	            window = Math.max(window, last[c] + 1);

	            last[c] = index;
	            best = Math.max(best, index - window + 1);
	        }
	        return best;
	    }
	  
	  
	  
	  public String sortStringIgnoreCase(String s) {
	      Character[] arr = s.chars()
	                         .mapToObj(c -> (char) c)
	                         .toArray(Character[]::new);
	      
//	      char[] chars = s.toCharArray();
//	      Arrays.sort(chars);
	      
	      Arrays.sort(arr, (a, b) ->
	          Character.compare(Character.toLowerCase(a),
	                            Character.toLowerCase(b)));

	      StringBuilder sb = new StringBuilder();
	      for (char c : arr) sb.append(c);
	      return sb.toString();
	  }


}
