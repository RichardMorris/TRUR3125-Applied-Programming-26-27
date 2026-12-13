package org.singsurf.jns3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * A singleton class that represents a global wall clock for the network simulation.
 * It maintains a tick count and allows listeners to be notified on each tick.
 * 
 * See <a href="../../../../../../Week9.md">Week 9</a> for details on modelling of time.
 */
public class GlobalWallClock {
	public static final int INIT = 0;
	public static final int RELEASE = 8;
	public static final int TCP = 4;
	
	static GlobalWallClock instance = null;
	int tickCount = 0;
	Map<Integer,List<TickListener>> listnersByPriority = new TreeMap<>();
	List<TickListener> initListners = new ArrayList<>();
	List<TickListener> releaseListners = new ArrayList<>();
	
	/**
	 * An interface for classes that want to listen for tick events from the GlobalWallClock.
	 */
	public interface TickListener {
		void onTick();
	}
	
	/**
	 * A private constructor to prevent instantiation of this class.
	 */
	private GlobalWallClock() {
		listnersByPriority.put(INIT, initListners);
		listnersByPriority.put(RELEASE, releaseListners);		
	}

	/**
	 * Move the clock forward by one tick and notify all registered listeners in order of their priority.
	 */
	public void advanceTime() {
		tickCount++;
		for(var lst : listnersByPriority.entrySet()) {
			for (TickListener listener : lst.getValue()) {
				listener.onTick();
			}
			
		}
	}
	
	/**
	 * Adds a tick listener with the default RELEASE priority.
	 *
	 * @param listener the listener to be added
	 */
	public void addTickListener(TickListener listener) {
		releaseListners.add(listener);
	}
	
	/**
	 * Adds a tick listener with a specified priority. Listeners with lower priority values are notified first.
	 *
	 * @param priority the priority of the listener
	 * @param listener the listener to be added
	 */
	public void addTickListener(int priority, TickListener listener) {
		listnersByPriority
			.computeIfAbsent(priority, k -> new ArrayList<>())
			.add(listener);
	}
	
	public void removeTickListener(TickListener listener) {
		for(var lst : listnersByPriority.entrySet()) {
			lst.getValue().remove(listener);
		}
	}
	
	public void clear() {
		for(var lst : listnersByPriority.entrySet()) {
			lst.getValue().clear();
		}
	}
	
	public int getTickCount() {
		return tickCount;
	}
	
	
	/**
	 * Returns the singleton instance of GlobalWallClock.
	 * If the instance does not exist, it creates a new one.
	 *
	 * @return the singleton instance of GlobalWallClock
	 */
	public static GlobalWallClock getInstance() {
		if (instance == null) {
			instance = new GlobalWallClock();
		}
		return instance;
	}

	public static int getTime() {
		return getInstance().getTickCount();
	}

	public static void advanceBy(int ticks) {
		for (int i = 0; i < ticks; i++) {
			getInstance().advanceTime();
		}
		
	}

}

