package two_pointer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ConvergingPointers {

	public static void main(String[] args) {

		int[] unsortednumbers = { 1, 8, 10, 15, 7, 6, 4 }; // target 8
		int[] sortedNumbers = { 1, 4, 6, 8, 12, 15, 21, 24, 30 }; // target 16

//		int[] res = twoSumSortedArray(sortedNumbers, 16);
//		System.out.println(res[0] + " , "+res[1]);

//		int[] res = twoSumunsorted(unsortednumbers, 8);
//		System.out.println(res[0] + " , "+res[1]);

		int[] heights = new int[] { 1, 8, 6, 2, 5, 4, 8, 3, 7 };
		int res = maxArea(heights);
		System.out.println(res);

	}

	/**
	 * 
	 * Two Sum II sorted
	 * 
	 * as they are sorted array : NOTE : sum < target move left pointer as it will
	 * be min value sum > target move right pointer as it will be max value
	 * 
	 */

	public static int[] twoSumSortedArray(int[] numbers, int target) {
		int left = 0, right = numbers.length - 1;

		while (left < right) {
			int sum = numbers[left] + numbers[right];

			if (sum == target) {
				return new int[] { left + 1, right + 1 }; // 1-based index
			} else if (sum < target) {
				left++;
			} else {
				right--;
			}
		}
		return new int[] { -1, -1 }; // never reached per problem statement
	}

	/**
	 * 
	 * Two Sum II sorted
	 * 
	 * unsorted array - map has the result(target - current) and value as index
	 * 
	 */

	public static int[] twoSumunsorted(int[] num, int target) {

		Map<Integer, Integer> map = new HashMap<>();

		for (int i = 0; i < num.length - 1; i++) {

			if (map.containsKey(target - num[i])) {
				return new int[] { map.get(target - num[i]) + 1, i + 1 };
			} else {
				map.put(num[i], i);
			}
		}
		return new int[] { -1, -1 };
	}

	/**
	 * 
	 * Container With Most Water : Maximize Area = (j-i) * min(height[i],height[j]))
	 * :: width * height
	 * 
	 */

	public static int maxArea(int[] height) {
		int left = 0, right = height.length - 1;
		int max = 0;
		int[] index = new int[2];

		while (left < right) {
			int h = Math.min(height[left], height[right]);
			int width = right - left;

			if (h * width > max) {
				index[0] = height[left];
				index[1] = height[right];
			}
			max = Math.max(max, h * width);

			if (height[left] < height[right]) {
				left++;
			} else {
				right--;
			}
		}
		System.out.println(index[0] + " , " + index[1]);
		return max;
	}

	/**
	 * 
	 * Palindrome : The characters or digits should be same from both sides
	 * 
	 * Ignore all except character or digits
	 * 
	 * 
	 */
	public boolean isPalindrome(String s) {
		int left = 0, right = s.length() - 1;

		while (left < right) {
			while (left < right && !Character.isLetterOrDigit(s.charAt(left))) {
				left++;
			}
			while (left < right && !Character.isLetterOrDigit(s.charAt(right))) {
				right--;
			}

			if (Character.toLowerCase(s.charAt(left)) != Character.toLowerCase(s.charAt(right))) {
				return false;
			}

			left++;
			right--;
		}
		return true;
	}
	
	
	/**
	 * 
	 *  3Sum - target (unique)
	 *  
	 * 
	 * */

	public List<List<Integer>> threeSumTarget(int[] nums, int target) {
		List<List<Integer>> res = new ArrayList<>();
		Arrays.sort(nums);

		for (int i = 0; i < nums.length - 2; i++) {

			// Skip duplicate first elements
			if (i > 0 && nums[i] == nums[i - 1])
				continue;

			int left = i + 1;
			int right = nums.length - 1;

			while (left < right) {
				int sum = nums[i] + nums[left] + nums[right];

				if (sum == target) {
					res.add(Arrays.asList(nums[i], nums[left], nums[right]));

					// Skip duplicates for left and right
					while (left < right && nums[left] == nums[left + 1])
						left++;
					while (left < right && nums[right] == nums[right - 1])
						right--;

					left++;
					right--;

				} else if (sum < target) {
					left++; // need bigger sum
				} else {
					right--; // need smaller sum
				}
			}
		}

		return res;
	}

}
