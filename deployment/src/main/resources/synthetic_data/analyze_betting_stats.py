#!/usr/bin/env python3

import pandas as pd
import numpy as np
from tqdm import tqdm
import sys

def calculate_user_statistics(user_data):
    """Calculate statistics for a single user's betting data."""
    
    # Calculate daily aggregates first
    daily_stats = user_data.groupby('Date').agg({
        'NumberofBets': 'sum',
        'Turnover': 'sum',  # total amount staked per day
        'Hold': 'sum'       # total amount lost per day
    }).reset_index()
    
    # Calculate payouts (Turnover - Hold = Payout)
    daily_stats['Payout'] = daily_stats['Turnover'] - daily_stats['Hold']
    
    # Calculate net position (Payout - Turnover = Net Position)
    daily_stats['NetPosition'] = daily_stats['Payout'] - daily_stats['Turnover']
    
    # Safe division function to handle zero division
    def safe_divide(numerator, denominator, default=0):
        return default if denominator == 0 else numerator / denominator
    
    stats = {
        'NUM_BETTING_DAYS': len(daily_stats),
        'AVG_BETS_PER_DAY': round(daily_stats['NumberofBets'].mean(), 2),
        'AVG_TOTAL_STAKE_PER_DAY': round(daily_stats['Turnover'].mean(), 2),
        'AVG_TOTAL_PAYOUT_PER_DAY': round(daily_stats['Payout'].mean(), 2),
        'AVG_TOTAL_NET_POSITION_PER_DAY': round(daily_stats['NetPosition'].mean(), 2),
        'AVG_STAKE_PER_BET': round(safe_divide(user_data['Turnover'].sum(), user_data['NumberofBets'].sum(), 0), 2),
        'NET_ROI': round(safe_divide((user_data['Turnover'].sum() - user_data['Hold'].sum() - user_data['Turnover'].sum()), user_data['Turnover'].sum(), 0), 2),
        'MAX_STAKE_PER_DAY': round(daily_stats['Turnover'].max(), 2),
        'MIN_STAKE_PER_DAY': round(daily_stats['Turnover'].min(), 2),
        'STDDEV_STAKE_PER_DAY': daily_stats['Turnover'].std(),  # keeping full precision
        'MAX_PAYOUT_PER_DAY': round(daily_stats['Payout'].max(), 2),
        'MIN_PAYOUT_PER_DAY': round(daily_stats['Payout'].min(), 2),
        'STDDEV_PAYOUT_PER_DAY': daily_stats['Payout'].std(),  # keeping full precision
        'MAX_NET_POSITION_PER_DAY': round(daily_stats['NetPosition'].max(), 2),
        'MIN_NET_POSITION_PER_DAY': round(daily_stats['NetPosition'].min(), 2),
        'STDDEV_NET_POSITION_PER_DAY': daily_stats['NetPosition'].std()  # keeping full precision
    }
    
    return stats


def process_betting_data(betting_input_file, demographics_input_file, output_file):
    try:
        print("Reading betting input file...")
        # First read everything as string
        betting_df = pd.read_csv(betting_input_file, dtype=str)
        
        print("Reading demographics input file...")
        # Read only USERID and RG_case columns from demographics file
        demographics_df = pd.read_csv(demographics_input_file, usecols=['USERID', 'RG_case'], dtype={'USERID': str, 'RG_case': int})
        
        # Validate RG_case values
        invalid_rg = demographics_df[~demographics_df['RG_case'].isin([0, 1])]
        if not invalid_rg.empty:
            print(f"Warning: Found {len(invalid_rg)} rows with invalid RG_case values. These should only be 0 or 1.")
            demographics_df = demographics_df[demographics_df['RG_case'].isin([0, 1])]

        print("\nAnalyzing missing values in betting data before conversion:")
        print(betting_df.isnull().sum())
        
        print("\nConverting betting data types...")
        # Convert columns one by one with error handling
        betting_df['UserID'] = pd.to_numeric(betting_df['UserID'], errors='coerce')
        betting_df['ProductType'] = pd.to_numeric(betting_df['ProductType'], errors='coerce')
        betting_df['Turnover'] = pd.to_numeric(betting_df['Turnover'], errors='coerce')
        betting_df['Hold'] = pd.to_numeric(betting_df['Hold'], errors='coerce')
        betting_df['NumberofBets'] = pd.to_numeric(betting_df['NumberofBets'], errors='coerce')
        betting_df['Date'] = pd.to_datetime(betting_df['Date'], errors='coerce')
        
        print("\nAnalyzing missing values after data type conversion:")
        missing_counts = betting_df.isnull().sum()
        print(missing_counts)
        
        # Data validation - only check critical identifying data
        critical_columns = ['UserID', 'Date']
        original_row_count = len(betting_df)
        
        print("\nChecking critical columns:", critical_columns)
        missing_critical = betting_df[betting_df[critical_columns].isnull().any(axis=1)]
        if not missing_critical.empty:
            print(f"\nFound {len(missing_critical)} rows with missing critical data:")
            for col in critical_columns:
                missing_count = missing_critical[col].isnull().sum()
                if missing_count > 0:
                    print(f"- Missing {col}: {missing_count} rows")
            
            betting_df = betting_df.dropna(subset=critical_columns)
            print(f"Removed {original_row_count - len(betting_df)} rows with missing critical data")
        
        # Fill missing Turnover and NumberofBets with 0
        print("\nFilling missing Turnover and NumberofBets with 0...")
        betting_df['Turnover'] = betting_df['Turnover'].fillna(0)
        betting_df['NumberofBets'] = betting_df['NumberofBets'].fillna(0)
        betting_df['Hold'] = betting_df['Hold'].fillna(0)  # Also fill Hold with 0 for consistency
        
        # Ensure NumberofBets is not negative
        invalid_bets = betting_df[betting_df['NumberofBets'] < 0]
        if len(invalid_bets) > 0:
            print(f"\nWarning: Found {len(invalid_bets)} rows with negative NumberofBets. Setting these to 0.")
            betting_df.loc[betting_df['NumberofBets'] < 0, 'NumberofBets'] = 0
        
        # Ensure Turnover is not negative
        invalid_turnover = betting_df[betting_df['Turnover'] < 0]
        if len(invalid_turnover) > 0:
            print(f"\nWarning: Found {len(invalid_turnover)} rows with negative Turnover. Setting these to 0.")
            betting_df.loc[betting_df['Turnover'] < 0, 'Turnover'] = 0
        
        # Report on Hold values
        negative_hold = betting_df[betting_df['Hold'] < 0]
        if len(negative_hold) > 0:
            print(f"\nFound {len(negative_hold)} rows with negative Hold (winning players)")
            print(f"Hold range: {betting_df['Hold'].min():.2f} to {betting_df['Hold'].max():.2f}")

        # Get unique users
        unique_users = betting_df['UserID'].unique()
        num_users = len(unique_users)
        print(f"\nNumber of unique UserIDs: {num_users:,}")
        
        # Process each user
        print("\nCalculating statistics for each user...")
        all_stats = []
        users_without_rg = 0
        
        for user_id in tqdm(unique_users, desc="Processing users"):
            user_data = betting_df[betting_df['UserID'] == user_id].copy()
            try:
                stats = calculate_user_statistics(user_data)
                stats['UserID'] = user_id
                
                # Add RG_case for this user
                user_rg = demographics_df[demographics_df['USERID'] == str(user_id)]
                if not user_rg.empty:
                    stats['RG_case'] = user_rg.iloc[0]['RG_case']
                else:
                    users_without_rg += 1
                    stats['RG_case'] = None
                
                all_stats.append(stats)
            except Exception as e:
                print(f"Warning: Error processing UserID {user_id}: {str(e)}")
                continue
        
        if users_without_rg > 0:
            print(f"\nWarning: {users_without_rg} users had no matching RG_case in demographics file")
        
        # Convert to DataFrame and reorder columns to put RG_case after UserID
        results_df = pd.DataFrame(all_stats)
        cols = results_df.columns.tolist()
        cols.remove('UserID')
        cols.remove('RG_case')
        cols = ['UserID', 'RG_case'] + cols
        results_df = results_df[cols]
        
        # Save results
        print(f"\nSaving results to {output_file}...")
        results_df.to_csv(output_file, index=False)
        print("Analysis complete!")
        
        return results_df
        
    except Exception as e:
        print(f"Error processing data: {str(e)}")
        raise

if __name__ == "__main__":
    if len(sys.argv) != 4:
        print("Usage: python analyze_betting_stats.py betting_input_file demographics_input_file output_file")
        print("Example: python analyze_betting_stats.py raw_dataset_II demographics_data betting_statistics")
        sys.exit(1)
    
    betting_input_file = sys.argv[1]
    demographics_input_file = sys.argv[2]
    output_file = sys.argv[3]
    process_betting_data(betting_input_file, demographics_input_file, output_file)